package io.github.sagnikdas53.umbreon.data

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.LauncherApps
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.text.Collator

/**
 * The list of launchable activities across every profile on the device, kept live.
 *
 * All work happens off the main thread; the UI only ever observes [apps].
 */
class AppRepository(
    private val context: Context,
    private val scope: CoroutineScope,
) {

    private val launcherApps = context.getSystemService(LauncherApps::class.java)
    private val userManager = context.getSystemService(UserManager::class.java)

    private val _apps = MutableStateFlow<List<AppEntry>>(emptyList())
    val apps: StateFlow<List<AppEntry>> = _apps.asStateFlow()

    private val _loading = MutableStateFlow(true)
    val loading: StateFlow<Boolean> = _loading.asStateFlow()

    private val reloadLock = Mutex()
    private var started = false

    private val callback = object : LauncherApps.Callback() {
        override fun onPackageRemoved(packageName: String, user: UserHandle) = reload()
        override fun onPackageAdded(packageName: String, user: UserHandle) = reload()
        override fun onPackageChanged(packageName: String, user: UserHandle) = reload()
        override fun onPackagesAvailable(names: Array<out String>, user: UserHandle, replacing: Boolean) = reload()
        override fun onPackagesUnavailable(names: Array<out String>, user: UserHandle, replacing: Boolean) = reload()
        override fun onPackagesSuspended(names: Array<out String>?, user: UserHandle) = reload()
        override fun onPackagesUnsuspended(names: Array<out String>?, user: UserHandle) = reload()
    }

    private val profileReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) = reload()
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

    fun reload() {
        scope.launch(Dispatchers.Default) {
            reloadLock.withLock {
                val loaded = query()
                _apps.value = loaded
                _loading.value = false
            }
        }
    }

    private fun query(): List<AppEntry> {
        val launcher = launcherApps ?: return emptyList()
        val self = Process.myUserHandle()
        val profiles = runCatching { userManager?.userProfiles }.getOrNull().orEmpty()
            .ifEmpty { listOf(self) }

        val entries = ArrayList<AppEntry>(256)
        for (user in profiles) {
            val serial = runCatching { userManager?.getSerialNumberForUser(user) ?: 0L }.getOrDefault(0L)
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
                    isWork = user != self,
                    info = activity,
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
        return entries
    }

    /** Resolves a persisted key back to a live entry, or null if the app is gone. */
    fun find(key: AppKey): AppEntry? = _apps.value.firstOrNull { it.key == key }

    fun userForSerial(serial: Long): UserHandle =
        runCatching { userManager?.getUserForSerialNumber(serial) }.getOrNull() ?: Process.myUserHandle()
}
