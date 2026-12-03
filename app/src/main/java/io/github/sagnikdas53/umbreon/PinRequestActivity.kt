package io.github.sagnikdas53.umbreon

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.app.Activity
import android.content.Intent
import android.content.pm.LauncherApps
import android.os.Bundle
import android.os.UserManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.sagnikdas53.umbreon.data.LauncherActions
import io.github.sagnikdas53.umbreon.data.PinnedShortcut
import io.github.sagnikdas53.umbreon.data.WidgetEntry
import io.github.sagnikdas53.umbreon.ui.theme.UmbreonTheme
import io.github.sagnikdas53.umbreon.widget.WidgetHostController

/**
 * Handles "add to home screen" from other apps: a shortcut (Chrome, Contacts, Maps) or a widget.
 * Asks once, then keeps the shortcut in the drawer's Shortcuts section or the widget on the home
 * screen. Nothing about the request is stored beyond the shortcut's package, id and profile.
 */
class PinRequestActivity : ComponentActivity() {

    /** A widget ID waiting on the system's bind dialog, kept across recreation. */
    private var pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
    private var request: LauncherApps.PinItemRequest? = null
    private var showDialog by mutableStateOf(true)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as UmbreonApp
        val launcherApps = getSystemService(LauncherApps::class.java)
        val request = runCatching { launcherApps?.getPinItemRequest(intent) }.getOrNull()
        if (request == null || !request.isValid) {
            finish()
            return
        }
        this.request = request
        pendingWidgetId = savedInstanceState?.getInt(KEY_PENDING, AppWidgetManager.INVALID_APPWIDGET_ID)
            ?: AppWidgetManager.INVALID_APPWIDGET_ID
        // Recreated while the bind dialog is up: wait for its result rather than asking again.
        if (pendingWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) showDialog = false

        val label: String
        val accept: () -> Unit
        when (request.requestType) {
            LauncherApps.PinItemRequest.REQUEST_TYPE_SHORTCUT -> {
                val info = request.shortcutInfo ?: return finish()
                label = LauncherActions.shortcutLabel(info).ifBlank { info.`package` }
                accept = {
                    if (runCatching { request.accept() }.getOrDefault(false)) {
                        val serial = runCatching {
                            getSystemService(UserManager::class.java)?.getSerialNumberForUser(info.userHandle) ?: 0L
                        }.getOrDefault(0L)
                        val pin = PinnedShortcut(info.`package`, info.id, serial).serialize()
                        app.settings.update { it.copy(pinnedShortcuts = (it.pinnedShortcuts - pin) + pin) }
                    }
                }
            }
            LauncherApps.PinItemRequest.REQUEST_TYPE_APPWIDGET -> {
                val provider = request.getAppWidgetProviderInfo(this) ?: return finish()
                label = provider.loadLabel(packageManager) ?: "Widget"
                accept = {
                    val host = AppWidgetHost(this, WidgetHostController.HOST_ID)
                    val id = runCatching { host.allocateAppWidgetId() }.getOrNull()
                    if (id != null) {
                        // The system only hands the provider an ID; binding it is the launcher's job.
                        val bound = runCatching {
                            AppWidgetManager.getInstance(this)
                                .bindAppWidgetIdIfAllowed(id, provider.profile, provider.provider, null)
                        }.getOrDefault(false)
                        if (bound) {
                            acceptWidget(request, provider, id)
                            finish()
                        } else {
                            // Not yet allowed to bind widgets: ask through the system's own dialog,
                            // and only accept the request once the person agrees.
                            // Recorded before the dialog opens, so the home screen's orphan
                            // cleanup keeps this id while the person decides. An id stranded by an
                            // earlier request that never came back is released here.
                            val stale = app.settings.pendingPinWidgetId
                            if (stale != AppWidgetManager.INVALID_APPWIDGET_ID && stale != id) {
                                runCatching { host.deleteAppWidgetId(stale) }
                            }
                            app.settings.pendingPinWidgetId = id
                            pendingWidgetId = id
                            val intent = Intent(AppWidgetManager.ACTION_APPWIDGET_BIND)
                                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, provider.provider)
                                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER_PROFILE, provider.profile)
                            val launched = runCatching {
                                @Suppress("DEPRECATION")
                                startActivityForResult(intent, REQUEST_BIND)
                                true
                            }.getOrDefault(false)
                            if (!launched) {
                                releasePending()
                                finish()
                            }
                        }
                    } else {
                        finish()
                    }
                }
            }
            else -> return finish()
        }

        setContent {
            val settings by app.settings.state.collectAsStateWithLifecycle()
            UmbreonTheme(settings) {
                val where = if (request.requestType == LauncherApps.PinItemRequest.REQUEST_TYPE_APPWIDGET) {
                    "the home screen"
                } else {
                    "Umbreon's Shortcuts, at the top of the app drawer"
                }
                if (showDialog) AlertDialog(
                    onDismissRequest = { finish() },
                    title = { Text("Add \"$label\"?") },
                    text = { Text("It will be added to $where.") },
                    confirmButton = {
                        TextButton(onClick = {
                            showDialog = false
                            accept()
                            if (request.requestType != LauncherApps.PinItemRequest.REQUEST_TYPE_APPWIDGET) finish()
                        }) { Text("Add") }
                    },
                    dismissButton = { TextButton(onClick = { finish() }) { Text("Cancel") } },
                )
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(KEY_PENDING, pendingWidgetId)
    }

    @Deprecated("The bind dialog uses a fixed request code so its result survives recreation")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        @Suppress("DEPRECATION")
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != REQUEST_BIND) return
        val id = pendingWidgetId
        val request = request
        val provider = request?.getAppWidgetProviderInfo(this)
        if (resultCode == Activity.RESULT_OK && id != AppWidgetManager.INVALID_APPWIDGET_ID &&
            request != null && provider != null
        ) {
            pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
            acceptWidget(request, provider, id)
            clearPinPending(id)
        } else {
            releasePending()
        }
        finish()
    }

    /** Accepts a widget request for an already bound [id], and keeps it on the home screen. */
    private fun acceptWidget(request: LauncherApps.PinItemRequest, provider: AppWidgetProviderInfo, id: Int) {
        val app = application as UmbreonApp
        val extras = Bundle().apply { putInt(AppWidgetManager.EXTRA_APPWIDGET_ID, id) }
        if (runCatching { request.accept(extras) }.getOrDefault(false)) {
            val minHeight = (provider.minHeight / resources.displayMetrics.density).toInt()
            val height = if (minHeight > 0) {
                minHeight.coerceIn(WidgetEntry.MIN_HEIGHT_DP, WidgetEntry.MAX_HEIGHT_DP)
            } else {
                WidgetEntry.DEFAULT_HEIGHT_DP
            }
            app.settings.addWidget(id, height)
        } else {
            runCatching { AppWidgetHost(this, WidgetHostController.HOST_ID).deleteAppWidgetId(id) }
        }
    }

    private fun releasePending() {
        val id = pendingWidgetId
        pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
        if (id != AppWidgetManager.INVALID_APPWIDGET_ID) {
            runCatching { AppWidgetHost(this, WidgetHostController.HOST_ID).deleteAppWidgetId(id) }
            clearPinPending(id)
        }
    }

    /** Hands [id] back to the normal cleanup, once it is either a committed widget or deleted. */
    private fun clearPinPending(id: Int) {
        val settings = (application as UmbreonApp).settings
        if (settings.pendingPinWidgetId == id) settings.pendingPinWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
    }

    private companion object {
        const val REQUEST_BIND = 7301
        const val KEY_PENDING = "pending_widget_id"
    }
}
