package io.github.sagnikdas53.umbreon.data

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.LauncherApps
import android.content.pm.ShortcutInfo
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.text.Collator
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

/**
 * The list of launchable activities across every profile on the device, kept live.
 *
 * All work happens off the main thread; the UI only ever observes [apps].
 */
class AppRepository(
    private val context: Context,
    private val scope: CoroutineScope,
    private val iconPacks: IconPacks? = null,
) {

    private val launcherApps = context.getSystemService(LauncherApps::class.java)
    private val userManager = context.getSystemService(UserManager::class.java)

    private val _apps = MutableStateFlow<List<AppEntry>>(emptyList())
    val apps: StateFlow<List<AppEntry>> = _apps.asStateFlow()

    /**
     * Bumped when any app's shortcuts change and on every reload, so pinned shortcuts are resolved
     * again even when the app list itself compares equal.
     */
    private val _shortcutGeneration = MutableStateFlow(0)
    val shortcutGeneration: StateFlow<Int> = _shortcutGeneration.asStateFlow()

    private val _privateSpace = MutableStateFlow<PrivateSpace?>(null)

    /** Android 15's Private Space, if the person set one up and Umbreon may see it; else null. */
    val privateSpace: StateFlow<PrivateSpace?> = _privateSpace.asStateFlow()

    private val _loading = MutableStateFlow(true)
    val loading: StateFlow<Boolean> = _loading.asStateFlow()

    private val reloadLock = Mutex()
    private var started = false

    /**
     * How many times the system has told us a given package changed, keyed by package and profile.
     * A component name and a label can both survive an update that swaps the app's icon, so this
     * counter is what makes such an entry -- and the icon cached for it -- compare unequal.
     */
    private val packageVersions = ConcurrentHashMap<String, Int>()

    /** Bumped for changes that affect every app at once, currently only a locale change. */
    private val epoch = AtomicInteger(0)

    private val _uninstalled = MutableSharedFlow<Pair<String, Long>>(extraBufferCapacity = 16)

    /** Package name and profile serial of each app the system reports as uninstalled (not updated). */
    val uninstalled: SharedFlow<Pair<String, Long>> = _uninstalled

    private val callback = object : LauncherApps.Callback() {
        override fun onPackageRemoved(packageName: String, user: UserHandle) {
            _uninstalled.tryEmit(packageName to serialFor(user))
            invalidate(user, arrayOf(packageName))
        }

        override fun onPackageAdded(packageName: String, user: UserHandle) =
            invalidate(user, arrayOf(packageName))

        override fun onPackageChanged(packageName: String, user: UserHandle) =
            invalidate(user, arrayOf(packageName))

        override fun onPackagesAvailable(names: Array<out String>, user: UserHandle, replacing: Boolean) =
            invalidate(user, names)

        override fun onPackagesUnavailable(names: Array<out String>, user: UserHandle, replacing: Boolean) =
            invalidate(user, names)

        override fun onPackagesSuspended(names: Array<out String>?, user: UserHandle) =
            invalidate(user, names)

        override fun onPackagesUnsuspended(names: Array<out String>?, user: UserHandle) =
            invalidate(user, names)

        override fun onShortcutsChanged(packageName: String, shortcuts: MutableList<ShortcutInfo>, user: UserHandle) {
            _shortcutGeneration.update { it + 1 }
        }
    }

    private val profileReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            // Labels and, for a few apps, icons are localised, so nothing cached survives.
            if (intent?.action == Intent.ACTION_LOCALE_CHANGED) epoch.incrementAndGet()
            reload()
        }
    }

    fun start() {
        if (started) return
        started = true
        launcherApps?.registerCallback(callback, Handler(Looper.getMainLooper()))

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_MANAGED_PROFILE_ADDED)
            addAction(Intent.ACTION_MANAGED_PROFILE_REMOVED)
            addAction(Intent.ACTION_MANAGED_PROFILE_AVAILABLE)
            addAction(Intent.ACTION_MANAGED_PROFILE_UNAVAILABLE)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                // Private Space is a profile but not a managed one, so it has broadcasts of its own.
                addAction(Intent.ACTION_PROFILE_ADDED)
                addAction(Intent.ACTION_PROFILE_REMOVED)
                addAction(Intent.ACTION_PROFILE_AVAILABLE)
                addAction(Intent.ACTION_PROFILE_UNAVAILABLE)
            }
            addAction(Intent.ACTION_LOCALE_CHANGED)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(profileReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("UnspecifiedRegisterReceiverFlag")
            context.registerReceiver(profileReceiver, filter)
        }
        reload()
    }

    /** Marks [names] as changed for [user] so their entries and icons are rebuilt, then reloads. */
    private fun invalidate(user: UserHandle, names: Array<out String>?) {
        val serial = serialFor(user)
        names?.forEach { name ->
            packageVersions.merge(versionKey(name, serial), 1) { old, increment -> old + increment }
            // An icon pack that was updated or removed can change every app's icon, so drop its
            // parsed mapping and give every entry a new version, which re-renders each icon.
            if (iconPacks?.forget(name) == true) epoch.incrementAndGet()
        }
        reload()
    }

    fun reload() {
        scope.launch(Dispatchers.Default) {
            reloadLock.withLock {
                val loaded = query()
                _apps.value = loaded
                _loading.value = false
                _shortcutGeneration.update { it + 1 }
            }
        }
    }

    private fun query(): List<AppEntry> {
        val launcher = launcherApps ?: return emptyList()
        val self = Process.myUserHandle()
        val profiles = runCatching { userManager?.userProfiles }.getOrNull().orEmpty()
            .ifEmpty { listOf(self) }

        val entries = ArrayList<AppEntry>(256)
        var privateSpace: PrivateSpace? = null
        for (user in profiles) {
            val serial = serialFor(user)
            val isPrivate = user != self && isPrivateProfile(launcher, user)
            if (isPrivate) {
                val locked = runCatching { userManager?.isQuietModeEnabled(user) }.getOrNull() ?: true
                privateSpace = PrivateSpace(user, locked)
                // A locked Private Space must not be visible or searchable at all.
                if (locked) continue
            }
            // A locked or unavailable profile throws instead of returning an empty list.
            val activities = runCatching { launcher.getActivityList(null, user) }.getOrNull().orEmpty()
            for (activity in activities) {
                val component = activity.componentName
                if (component.packageName == context.packageName) continue
                entries += AppEntry(
                    key = AppKey(component.packageName, component.className, serial),
                    label = activity.label?.toString().orEmpty()
                        .ifBlank { component.packageName },
                    user = user,
                    isWork = user != self && !isPrivate,
                    info = activity,
                    version = versionFor(component.packageName, serial),
                    isPrivate = isPrivate,
                )
            }
        }

        val collator = Collator.getInstance().apply { strength = Collator.SECONDARY }
        val byLabel = Comparator<AppEntry> { first, second -> collator.compare(first.label, second.label) }
        entries.sortWith(
            byLabel
                .thenBy { it.key.packageName }
                .thenBy { it.key.userSerial }
        )
        _privateSpace.value = privateSpace
        return entries
    }

    private fun isPrivateProfile(launcher: LauncherApps, user: UserHandle): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) return false
        val info = runCatching { launcher.getLauncherUserInfo(user) }.getOrNull() ?: return false
        return info.userType == UserManager.USER_TYPE_PROFILE_PRIVATE
    }

    /**
     * Locks or unlocks Private Space. Unlocking makes the system ask for the space's own lock
     * first; Umbreon never sees it. The profile broadcasts then reload the list.
     */
    fun setPrivateSpaceLocked(locked: Boolean) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) return
        val space = _privateSpace.value ?: return
        runCatching { userManager?.requestQuietModeEnabled(locked, space.user) }
    }

    private fun serialFor(user: UserHandle): Long =
        runCatching { userManager?.getSerialNumberForUser(user) ?: 0L }.getOrDefault(0L)

    private fun versionKey(packageName: String, serial: Long): String = "$packageName/$serial"

    /**
     * Only ever increases: [epoch] is added rather than resetting the per-package counters, so a
     * device-wide invalidation can never hand back a version an entry already had.
     */
    private fun versionFor(packageName: String, serial: Long): Int =
        epoch.get() + (packageVersions[versionKey(packageName, serial)] ?: 0)

    /** Resolves a persisted key back to a live entry, or null if the app is gone. */
    fun find(key: AppKey): AppEntry? = _apps.value.firstOrNull { it.key == key }

    fun userForSerial(serial: Long): UserHandle =
        runCatching { userManager?.getUserForSerialNumber(serial) }.getOrNull() ?: Process.myUserHandle()
}

/** Android 15's Private Space: its profile and whether it is locked right now. */
data class PrivateSpace(val user: UserHandle, val locked: Boolean)
