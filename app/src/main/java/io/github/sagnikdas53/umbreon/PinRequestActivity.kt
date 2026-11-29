package io.github.sagnikdas53.umbreon

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as UmbreonApp
        val launcherApps = getSystemService(LauncherApps::class.java)
        val request = runCatching { launcherApps?.getPinItemRequest(intent) }.getOrNull()
        if (request == null || !request.isValid) {
            finish()
            return
        }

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
                            runCatching { host.deleteAppWidgetId(id) }
                        }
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
                AlertDialog(
                    onDismissRequest = { finish() },
                    title = { Text("Add \"$label\"?") },
                    text = { Text("It will be added to $where.") },
                    confirmButton = {
                        TextButton(onClick = { accept(); finish() }) { Text("Add") }
                    },
                    dismissButton = { TextButton(onClick = { finish() }) { Text("Cancel") } },
                )
            }
        }
    }
}
