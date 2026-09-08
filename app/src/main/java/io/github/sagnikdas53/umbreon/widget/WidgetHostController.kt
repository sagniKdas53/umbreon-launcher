package io.github.sagnikdas53.umbreon.widget

import android.app.Activity
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Intent
import android.os.Process
import android.os.UserManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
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

    private val _providerGeneration = MutableStateFlow(0)

    /**
     * Bumped every time the launcher comes back to the foreground, as a key for anything that
     * caches a [providerInfo] lookup.
     *
     * A provider can be missing for reasons that later go away -- a work profile turned off, an
     * app mid-update -- and none of them change a widget's id or its stored entry. Enabling a
     * profile happens in system settings, which stops the launcher, so returning to it is exactly
     * the moment to ask again rather than keep showing "no longer available" forever. The app
     * list is reloaded on the same signal, for the same reason.
     */
    val providerGeneration: StateFlow<Int> = _providerGeneration.asStateFlow()

    private val bindLauncher = activity.registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val id = resolvePending(result.data)
        if (id == AppWidgetManager.INVALID_APPWIDGET_ID) return@registerForActivityResult
        if (result.resultCode == Activity.RESULT_OK) {
            configureOrAdd(id)
        } else {
            releasePending()
        }
    }

    fun onStart() {
        if (listening) return
        listening = runCatching { host.startListening() }.isSuccess
        pruneOrphanIds()
        _providerGeneration.value++
    }

    fun onStop() {
        if (!listening) return
        listening = false
        runCatching { host.stopListening() }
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
        val launched = runCatching { bindLauncher.launch(intent) }.isSuccess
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

    /** Called by the activity's onActivityResult override. */
    fun onConfigureResult(requestCode: Int, resultCode: Int, data: Intent?) {
        if (requestCode != REQUEST_CONFIGURE) return
        val id = resolvePending(data)
        if (id == AppWidgetManager.INVALID_APPWIDGET_ID) return
        if (resultCode == Activity.RESULT_OK) {
            commit(id, providerInfo(id))
        } else {
            releasePending()
        }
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
        for (id in owned) {
            if (id !in known && id != pendingId) runCatching { host.deleteAppWidgetId(id) }
        }
    }

    private companion object {
        // Arbitrary but stable: changing it would orphan every widget the user has added.
        const val HOST_ID = 0x554D
        const val REQUEST_CONFIGURE = 0x5701
    }
}
