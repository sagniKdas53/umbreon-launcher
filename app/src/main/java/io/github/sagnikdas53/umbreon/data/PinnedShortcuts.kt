package io.github.sagnikdas53.umbreon.data

import android.content.Context
import android.content.pm.LauncherApps
import android.content.pm.ShortcutInfo
import android.os.UserManager
import androidx.compose.runtime.Immutable

/** Identity of a shortcut another app pinned to Umbreon ("add to home screen"). */
@Immutable
data class PinnedShortcut(val packageName: String, val id: String, val userSerial: Long) {
    fun serialize(): String = "$packageName|$userSerial|$id"

    companion object {
        fun deserialize(value: String): PinnedShortcut? {
            val parts = value.split('|', limit = 3)
            if (parts.size != 3 || parts[0].isBlank() || parts[2].isBlank()) return null
            val serial = parts[1].toLongOrNull() ?: return null
            return PinnedShortcut(parts[0], parts[2], serial)
        }
    }
}

/** A pinned shortcut that still resolves, ready to show and start. */
@Immutable
class LiveShortcut(val pin: PinnedShortcut, val info: ShortcutInfo, val label: String) {
    internal val searchKey = AppSearch.Prepared(label)

    /** Changes whenever the source app updates the shortcut, including only its icon. */
    val revision: Long = runCatching { info.lastChangedTimestamp }.getOrDefault(0L)

    override fun equals(other: Any?) =
        other is LiveShortcut && other.pin == pin && other.label == label && other.revision == revision
    override fun hashCode() = (pin.hashCode() * 31 + label.hashCode()) * 31 + revision.hashCode()
}

object PinnedShortcuts {

    /** Resolves pins through the system. Only works while Umbreon is the default home app. */
    fun load(context: Context, pins: List<PinnedShortcut>): List<LiveShortcut> {
        if (pins.isEmpty()) return emptyList()
        val launcherApps = context.getSystemService(LauncherApps::class.java) ?: return emptyList()
        if (!runCatching { launcherApps.hasShortcutHostPermission() }.getOrDefault(false)) return emptyList()
        val users = context.getSystemService(UserManager::class.java)
        val results = ArrayList<LiveShortcut>()
        for ((key, group) in pins.groupBy { it.packageName to it.userSerial }) {
            // A pin whose profile is gone (work profile removed, or a serial from another device)
            // is skipped rather than looked up in the personal profile, where it means nothing.
            val user = runCatching { users?.getUserForSerialNumber(key.second) }.getOrNull() ?: continue
            val query = LauncherApps.ShortcutQuery()
                .setPackage(key.first)
                .setShortcutIds(group.map { it.id })
                .setQueryFlags(LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED)
            val found = runCatching { launcherApps.getShortcuts(query, user) }.getOrNull().orEmpty()
            for (info in found) {
                if (!info.isEnabled) continue
                val pin = group.firstOrNull { it.id == info.id } ?: continue
                results += LiveShortcut(pin, info, LauncherActions.shortcutLabel(info).ifBlank { info.`package` })
            }
        }
        return results.sortedBy { it.label.lowercase() }
    }

    /** Tells the system Umbreon no longer pins [pin]; the shortcut's app is told too. */
    fun unpin(context: Context, pin: PinnedShortcut, remaining: List<PinnedShortcut>) {
        val launcherApps = context.getSystemService(LauncherApps::class.java) ?: return
        val users = context.getSystemService(UserManager::class.java)
        val user = runCatching { users?.getUserForSerialNumber(pin.userSerial) }.getOrNull() ?: return
        val keep = remaining.filter { it.packageName == pin.packageName && it.userSerial == pin.userSerial }.map { it.id }
        runCatching { launcherApps.pinShortcuts(pin.packageName, keep, user) }
    }
}
