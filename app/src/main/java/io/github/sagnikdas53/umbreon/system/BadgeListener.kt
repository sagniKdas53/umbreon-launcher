package io.github.sagnikdas53.umbreon.system

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.UserManager
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.compose.runtime.Immutable
import io.github.sagnikdas53.umbreon.UmbreonApp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** One notification as the long-press menu shows it. Held in memory only, never written. */
@Immutable
data class NotificationPreview(val key: String, val title: String, val text: String)

/** Badge state for one app: how many notifications it has, and their previews. */
@Immutable
data class AppNotifications(val count: Int, val previews: List<NotificationPreview>)

/**
 * Optional notification listener behind unread badges. It only runs once the person grants
 * notification access in system settings, and stops itself if badges are switched off in Umbreon.
 *
 * Counts and previews live in memory for as long as the service is connected. Nothing is written
 * to disk, logged or exported, and with no network permission nothing can leave the device.
 */
class BadgeListener : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        if (!badgesWanted()) {
            Badges.clear()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) requestUnbind()
            return
        }
        current = this
        refresh()
    }

    override fun onListenerDisconnected() {
        if (current === this) current = null
        Badges.clear()
        super.onListenerDisconnected()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) = refresh()

    override fun onNotificationRemoved(sbn: StatusBarNotification?) = refresh()

    private fun badgesWanted(): Boolean =
        (application as? UmbreonApp)?.settings?.current?.badges ?: false

    private fun refresh() {
        if (!badgesWanted()) {
            Badges.clear()
            return
        }
        val active = runCatching { activeNotifications }.getOrNull().orEmpty()
        val users = getSystemService(UserManager::class.java)
        Badges.publish(
            Badges.group(active.toList()) { sbn ->
                val serial = runCatching { users?.getSerialNumberForUser(sbn.user) ?: 0L }.getOrDefault(0L)
                "${sbn.packageName}/$serial"
            }
        )
    }

    companion object {
        @Volatile
        private var current: BadgeListener? = null

        fun isGranted(context: Context): Boolean {
            val enabled = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners").orEmpty()
            val ours = ComponentName(context, BadgeListener::class.java)
            return enabled.split(':').any { ComponentName.unflattenFromString(it) == ours }
        }

        fun openSettings(context: Context) {
            runCatching {
                context.startActivity(
                    Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS")
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
        }

        /** Asks the system to reconnect after badges are switched back on. */
        fun rebind(context: Context) {
            if (current != null) {
                current?.refresh()
                return
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                runCatching { requestRebind(ComponentName(context, BadgeListener::class.java)) }
            }
        }

        /**
         * Disconnects the running listener when badges are switched off, so it stops receiving
         * notification events instead of only hiding the counts.
         */
        fun release() {
            Badges.clear()
            val listener = current ?: return
            current = null
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) runCatching { listener.requestUnbind() }
        }

        /** Connects or disconnects the listener to match the badges setting. */
        fun reconcile(context: Context, wanted: Boolean) {
            if (!wanted) release() else if (isGranted(context)) rebind(context)
        }

        fun dismiss(key: String) {
            runCatching { current?.cancelNotification(key) }
        }
    }
}

/** The badge counts the UI reads. */
object Badges {
    private val _state = MutableStateFlow<Map<String, AppNotifications>>(emptyMap())
    val state: StateFlow<Map<String, AppNotifications>> = _state.asStateFlow()

    fun publish(value: Map<String, AppNotifications>) {
        _state.value = value
    }

    fun clear() {
        _state.value = emptyMap()
    }

    /** The parts of a notification that badges use, so grouping can be tested off-device. */
    internal class Item(
        val app: String,
        val flags: Int,
        val number: Int,
        val postTime: Long,
        val key: String,
        val title: String,
        val text: String,
    )

    internal fun group(notifications: List<StatusBarNotification>, appOf: (StatusBarNotification) -> String) =
        groupItems(
            notifications.map { sbn ->
                val notification = sbn.notification
                val extras = notification?.extras
                Item(
                    app = appOf(sbn),
                    flags = notification?.flags ?: 0,
                    number = notification?.number ?: 0,
                    postTime = sbn.postTime,
                    key = sbn.key,
                    title = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty(),
                    text = extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty(),
                )
            }
        )

    /** Ongoing notifications (music, navigation) and group summaries are not unread items. */
    internal fun groupItems(items: List<Item>): Map<String, AppNotifications> =
        items.asSequence()
            .filter { it.flags and Notification.FLAG_ONGOING_EVENT == 0 }
            .filter { it.flags and Notification.FLAG_GROUP_SUMMARY == 0 }
            .groupBy { it.app }
            .mapValues { (_, list) ->
                AppNotifications(
                    count = list.sumOf { it.number.coerceAtLeast(1) },
                    previews = list.sortedByDescending { it.postTime }.take(4)
                        .map { NotificationPreview(it.key, it.title, it.text) },
                )
            }
}
