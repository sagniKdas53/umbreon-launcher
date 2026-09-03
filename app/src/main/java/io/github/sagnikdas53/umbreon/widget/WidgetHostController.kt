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

    private var pendingId = AppWidgetManager.INVALID_APPWIDGET_ID
    private var listening = false

    private val bindLauncher = activity.registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val id = pendingId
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
    fun onConfigureResult(requestCode: Int, resultCode: Int) {
        if (requestCode != REQUEST_CONFIGURE) return
        val id = pendingId
        if (id == AppWidgetManager.INVALID_APPWIDGET_ID) return
        if (resultCode == Activity.RESULT_OK) {
            commit(id, providerInfo(id))
        } else {
            releasePending()
        }
    }

    private fun commit(appWidgetId: Int, info: AppWidgetProviderInfo?) {
        pendingId = AppWidgetManager.INVALID_APPWIDGET_ID
        settings.addWidget(appWidgetId, defaultHeightDp(info))
    }

    private fun releasePending() {
        val id = pendingId
        pendingId = AppWidgetManager.INVALID_APPWIDGET_ID
        if (id != AppWidgetManager.INVALID_APPWIDGET_ID) {
            runCatching { host.deleteAppWidgetId(id) }
        }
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

    /** Ids the host still owns but that no widget on the home screen refers to. */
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
