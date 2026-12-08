package io.github.sagnikdas53.umbreon.data

import android.content.Context
import android.content.pm.LauncherApps
import android.content.pm.ShortcutInfo
import android.os.UserHandle
import androidx.compose.runtime.Immutable

/**
 * One of the shortcuts an installed app publishes ("Compose", "New tab", "Scan"), the same ones its
 * long-press menu shows. Indexed so search can find actions inside apps, all on the device: the
 * list comes from the system, not from any server.
 */
@Immutable
class AppShortcut(val info: ShortcutInfo, val label: String, val appLabel: String) {
    internal val searchKey = AppSearch.Prepared(label)

    /** Stable across reloads, for list keys. */
    val id: String = "${info.`package`}|${info.userHandle.hashCode()}|${info.id}"

    /** Changes whenever the source app updates the shortcut, including only its icon. */
    val revision: Long = runCatching { info.lastChangedTimestamp }.getOrDefault(0L)

    override fun equals(other: Any?) =
        other is AppShortcut && other.id == id && other.label == label && other.revision == revision
    override fun hashCode() = (id.hashCode() * 31 + label.hashCode()) * 31 + revision.hashCode()
}

object AppShortcutSearch {

    /**
     * Every enabled manifest and dynamic shortcut of [apps], the apps search may show. One system
     * call per profile, made only while search is open; the result lives in memory and is never
     * stored. Empty unless Umbreon is the default home app, which is what the system requires.
     */
    fun load(context: Context, apps: List<AppEntry>): List<AppShortcut> {
        if (apps.isEmpty()) return emptyList()
        val launcherApps = context.getSystemService(LauncherApps::class.java) ?: return emptyList()
        if (!runCatching { launcherApps.hasShortcutHostPermission() }.getOrDefault(false)) return emptyList()

        val results = ArrayList<AppShortcut>()
        for ((user, entries) in apps.groupBy { it.user }) {
            // A shortcut belongs to one activity; only those of activities in the list count, so a
            // hidden app's actions stay as hidden as the app.
            val labels = entries.associate { it.componentName to it.label }
            val byPackage = entries.groupBy({ it.packageName }, { it.label })
            val found = query(launcherApps, user) ?: continue
            for (info in found) {
                if (!info.isEnabled) continue
                // A shortcut tied to an activity that is not listed (say, a hidden one) stays out;
                // only one with no activity falls back to its package's single listed entry.
                val activity = info.activity
                val appLabel = (if (activity != null) labels[activity] else byPackage[info.`package`]?.singleOrNull())
                    ?: continue
                val label = LauncherActions.shortcutLabel(info)
                if (label.isNotBlank()) results += AppShortcut(info, label, appLabel)
            }
        }
        // Within an app, the order the app itself gives; [best] keeps it for equal scores.
        return results.sortedBy { it.info.rank }
    }

    private fun query(launcherApps: LauncherApps, user: UserHandle): List<ShortcutInfo>? {
        val query = LauncherApps.ShortcutQuery().setQueryFlags(
            LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST or LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC
        )
        // A locked or paused profile throws rather than returning nothing.
        return runCatching { launcherApps.getShortcuts(query, user) }.getOrNull()
    }

    /**
     * Best matches for [rawQuery], at most [limit]. Only whole-label, word-start and initials
     * matches count, so "ca" does not fill the list with every shortcut that has a "c" and an "a".
     */
    fun search(shortcuts: List<AppShortcut>, rawQuery: String, limit: Int = 4): List<AppShortcut> =
        best(shortcuts, rawQuery, limit) { it.searchKey }

    /** The ranking itself, apart from [ShortcutInfo] so it can be unit tested. Ties keep list order. */
    internal fun <T> best(items: List<T>, rawQuery: String, limit: Int, keyOf: (T) -> AppSearch.Prepared): List<T> {
        val query = AppSearch.normalize(rawQuery)
        if (query.length < 2 || items.isEmpty()) return emptyList()
        return items.asSequence()
            .map { it to AppSearch.score(keyOf(it), query) }
            .filter { it.second >= MIN_SCORE }
            .sortedByDescending { it.second }
            .take(limit)
            .map { it.first }
            .toList()
    }

    /** Initials and better. See [AppSearch.score]. */
    internal const val MIN_SCORE = 7_000
}
