package io.github.sagnikdas53.umbreon.widget

import android.app.Activity
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Intent
import android.content.pm.LauncherApps
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import io.github.sagnikdas53.umbreon.data.SettingsRepository
import io.github.sagnikdas53.umbreon.data.WidgetEntry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Hosts home-screen app widgets.
 *
 * Binding a widget is a three-step dance: allocate an id, get permission to bind it (silently if
 * the system trusts us, otherwise through the system's consent dialog), then run the widget's own
 * configuration activity if it has one. Any step can be cancelled, and each failure path has to
 * release the allocated id or it leaks for the lifetime of the install.
 */
class WidgetHostController(
    private val activity: ComponentActivity,
    private val settings: SettingsRepository,
) {

    val appWidgetManager: AppWidgetManager = AppWidgetManager.getInstance(activity)
    val host: AppWidgetHost = AppWidgetHost(activity, HOST_ID)

    /**
     * Backed by preferences rather than a field: the bind dialog and a provider's configuration
     * activity are other processes, and this one can be recreated or killed while either is in
     * front. A forgotten id would be neither committed nor recognised as pending, so
     * [pruneOrphanIds] would delete the widget the user had just finished configuring.
     */
    private var pendingId: Int
        get() = settings.pendingWidgetId
        set(value) {
            if (settings.pendingWidgetId != value) settings.pendingWidgetId = value
        }

    private var listening = false
    private var watchingPackages = false

    private val _providerGeneration = MutableStateFlow(0)

    /**
     * A key for anything that caches a [providerInfo] lookup.
     *
     * A provider can be missing for reasons that later go away -- a work profile turned off, an
     * app mid-update -- and none of them change a widget's id or its stored entry, so without a
     * key of their own those lookups would keep reporting "no longer available" forever. It is
     * bumped when the launcher returns to the foreground, which covers a profile enabled from
     * system settings, and on package callbacks, which cover an update that lands while the
     * launcher is still on screen.
     */
    val providerGeneration: StateFlow<Int> = _providerGeneration.asStateFlow()

    private val launcherApps = activity.getSystemService(LauncherApps::class.java)

    private val packageCallback = object : LauncherApps.Callback() {
        override fun onPackageRemoved(packageName: String, user: UserHandle) = invalidateProviders()
        override fun onPackageAdded(packageName: String, user: UserHandle) = invalidateProviders()
        override fun onPackageChanged(packageName: String, user: UserHandle) = invalidateProviders()
        override fun onPackagesAvailable(names: Array<out String>, user: UserHandle, replacing: Boolean) =
            invalidateProviders()

        override fun onPackagesUnavailable(names: Array<out String>, user: UserHandle, replacing: Boolean) =
            invalidateProviders()

        override fun onPackagesSuspended(names: Array<out String>?, user: UserHandle) = invalidateProviders()
        override fun onPackagesUnsuspended(names: Array<out String>?, user: UserHandle) = invalidateProviders()
    }

    fun onStart() {
        // Each of these is tracked separately so it stays balanced on its own: sharing one flag
        // would leak the package callback for the life of the process on any start where
        // startListening happened to fail.
        if (!listening) {
            listening = runCatching { host.startListening() }.isSuccess
        }
        if (!watchingPackages) {
            // Watched only while the launcher is on screen; off screen, the bump on the next
            // onStart covers whatever changed in the meantime.
            watchingPackages = runCatching {
                launcherApps?.registerCallback(packageCallback, Handler(Looper.getMainLooper()))
                true
            }.getOrDefault(false)
        }
        pruneOrphanIds()
        invalidateProviders()
    }

    fun onStop() {
        if (listening) {
            listening = false
            runCatching { host.stopListening() }
        }
        if (watchingPackages) {
            watchingPackages = false
            runCatching { launcherApps?.unregisterCallback(packageCallback) }
        }
    }

    private fun invalidateProviders() {
        _providerGeneration.value++
    }

    /** Every widget provider installed for any profile on this device. */
    fun providers(): List<AppWidgetProviderInfo> {
        val userManager = activity.getSystemService(UserManager::class.java)
        val profiles = runCatching { userManager?.userProfiles }.getOrNull()
            .orEmpty()
            .ifEmpty { listOf(Process.myUserHandle()) }
        return profiles.flatMap { user ->
            runCatching { appWidgetManager.getInstalledProvidersForProfile(user) }.getOrNull().orEmpty()
        }
    }

    fun providerInfo(appWidgetId: Int): AppWidgetProviderInfo? =
        runCatching { appWidgetManager.getAppWidgetInfo(appWidgetId) }.getOrNull()

    /** Entry point from the widget picker. */
    fun requestWidget(provider: AppWidgetProviderInfo) {
        releasePending()
        val id = runCatching { host.allocateAppWidgetId() }
            .getOrDefault(AppWidgetManager.INVALID_APPWIDGET_ID)
        if (id == AppWidgetManager.INVALID_APPWIDGET_ID) {
            Toast.makeText(activity, "Could not add that widget", Toast.LENGTH_SHORT).show()
            return
        }
        pendingId = id

        val bound = runCatching {
            appWidgetManager.bindAppWidgetIdIfAllowed(id, provider.profile, provider.provider, null)
        }.getOrDefault(false)

        if (bound) {
            configureOrAdd(id)
            return
        }

        val intent = Intent(AppWidgetManager.ACTION_APPWIDGET_BIND)
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, provider.provider)
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER_PROFILE, provider.profile)
        val launched = runCatching {
            @Suppress("DEPRECATION")
            activity.startActivityForResult(intent, REQUEST_BIND)
            true
        }.getOrDefault(false)
        if (!launched) releasePending()
    }

    private fun configureOrAdd(appWidgetId: Int) {
        val info = providerInfo(appWidgetId)
        if (info?.configure != null) {
            val launched = runCatching {
                host.startAppWidgetConfigureActivityForResult(
                    activity,
                    appWidgetId,
                    0,
                    REQUEST_CONFIGURE,
                    null,
                )
                true
            }.getOrDefault(false)
            // Some widgets declare a configuration activity that refuses to start; keep the
            // widget rather than dropping it on the floor.
            if (!launched) commit(appWidgetId, info)
            return
        }
        commit(appWidgetId, info)
    }

    /**
     * Called by the activity's onActivityResult override, for both steps that leave the launcher.
     *
     * Both use a fixed request code rather than `ActivityResultRegistry`. The activity is
     * `stateNotNeeded`, so the system may recreate it with no saved instance state while the
     * system's bind dialog or a configuration activity is in front, and the registry's
     * request-code mapping does not survive that -- the result would never reach its callback and
     * a widget the user just granted permission for would be dropped. A constant survives it.
     */
    fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        if (requestCode != REQUEST_BIND && requestCode != REQUEST_CONFIGURE) return
        val id = resolvePending(data)
        if (id == AppWidgetManager.INVALID_APPWIDGET_ID) return
        if (resultCode != Activity.RESULT_OK) {
            releasePending()
            return
        }
        // Binding is only the first step; configuration, if any, still has to run.
        if (requestCode == REQUEST_BIND) configureOrAdd(id) else commit(id, providerInfo(id))
    }

    /**
     * Both the bind dialog and a configuration activity echo the widget id back in their result,
     * which is the more reliable of the two sources: it survives even a wipe of our stored state.
     */
    private fun resolvePending(data: Intent?): Int {
        val echoed = data?.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID,
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID
        if (echoed != AppWidgetManager.INVALID_APPWIDGET_ID) {
            pendingId = echoed
            return echoed
        }
        return pendingId
    }

    private fun commit(appWidgetId: Int, info: AppWidgetProviderInfo?) {
        // Record the widget before dropping the pending marker, never the other way round: an
        // id that is in neither place is an orphan the next prune would delete.
        settings.addWidget(appWidgetId, defaultHeightDp(info))
        pendingId = AppWidgetManager.INVALID_APPWIDGET_ID
    }

    private fun releasePending() {
        val id = pendingId
        pendingId = AppWidgetManager.INVALID_APPWIDGET_ID
        if (id == AppWidgetManager.INVALID_APPWIDGET_ID) return
        // A pending id that is already on the home screen was committed by a run that died
        // before it could clear the marker. It is a live widget, not a leak.
        if (settings.current.widgets.any { it.id == id }) return
        runCatching { host.deleteAppWidgetId(id) }
    }

    fun removeWidget(appWidgetId: Int) {
        settings.removeWidget(appWidgetId)
        runCatching { host.deleteAppWidgetId(appWidgetId) }
    }

    private fun defaultHeightDp(info: AppWidgetProviderInfo?): Int {
        val density = activity.resources.displayMetrics.density
        val minHeightDp = ((info?.minHeight ?: 0) / density).toInt()
        return minHeightDp.coerceIn(WidgetEntry.MIN_HEIGHT_DP, WidgetEntry.MAX_HEIGHT_DP)
            .takeIf { minHeightDp > 0 } ?: WidgetEntry.DEFAULT_HEIGHT_DP
    }

    /**
     * Ids the host still owns but that no widget on the home screen refers to.
     *
     * The pending id is deliberately spared: it belongs to a flow that may still be in front of
     * us. If that flow is instead abandoned outright -- the process is killed and never gets the
     * result -- the id survives here until the next [requestWidget] releases it, so at most one
     * can ever be stranded.
     */
    private fun pruneOrphanIds() {
        val known = settings.current.widgets.map { it.id }.toSet()
        val owned = runCatching { host.appWidgetIds }.getOrNull() ?: return
        val pinning = settings.pendingPinWidgetId
        for (id in owned) {
            if (id !in known && id != pendingId && id != pinning) runCatching { host.deleteAppWidgetId(id) }
        }
    }

    internal companion object {
        // Arbitrary but stable: changing it would orphan every widget the user has added.
        const val HOST_ID = 0x554D
        const val REQUEST_BIND = 0x5700
        const val REQUEST_CONFIGURE = 0x5701
    }
}
