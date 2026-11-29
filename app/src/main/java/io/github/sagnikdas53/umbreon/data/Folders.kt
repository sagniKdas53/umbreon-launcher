package io.github.sagnikdas53.umbreon.data

import androidx.compose.runtime.Immutable
import org.json.JSONArray
import org.json.JSONObject

enum class FolderShape { CIRCLE, SQUIRCLE, SQUARE }

/** A named group of apps that sits in one dock slot. [apps] holds serialised [AppKey]s. */
@Immutable
data class Folder(val name: String, val apps: List<String>) {
    companion object {
        const val PREFIX = "folder:"

        fun dockId(id: String) = PREFIX + id

        fun idOf(dockEntry: String): String? = dockEntry.removePrefix(PREFIX).takeIf { dockEntry.startsWith(PREFIX) }

        fun encode(folders: Map<String, Folder>): String = JSONObject().apply {
            for ((id, folder) in folders) {
                put(id, JSONObject().put("name", folder.name).put("apps", JSONArray(folder.apps)))
            }
        }.toString()

        fun decode(text: String?): Map<String, Folder> {
            if (text.isNullOrBlank()) return emptyMap()
            return runCatching {
                val json = JSONObject(text)
                json.keys().asSequence().mapNotNull { id ->
                    val item = json.optJSONObject(id) ?: return@mapNotNull null
                    val apps = item.optJSONArray("apps") ?: JSONArray()
                    val list = (0 until apps.length()).mapNotNull { apps.optString(it, null)?.takeIf(String::isNotBlank) }
                    id to Folder(item.optString("name", "Folder").ifBlank { "Folder" }, list.distinct())
                }.toMap()
            }.getOrDefault(emptyMap())
        }
    }
}

/** One dock slot: an app or a folder of apps. */
@Immutable
sealed interface DockItem {
    val id: String

    @Immutable
    data class App(val entry: AppEntry) : DockItem {
        override val id: String get() = entry.key.serialize()
    }

    @Immutable
    data class Group(val folderId: String, val name: String, val apps: List<AppEntry>) : DockItem {
        override val id: String get() = Folder.dockId(folderId)
    }
}
