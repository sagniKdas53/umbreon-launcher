package io.github.sagnikdas53.umbreon.data

import androidx.compose.runtime.Immutable

/** Gestures the home screen understands. */
enum class GestureType(val title: String) {
    SWIPE_UP("Swipe up"),
    SWIPE_DOWN("Swipe down"),
    SWIPE_LEFT("Swipe left"),
    SWIPE_RIGHT("Swipe right"),
    DOUBLE_TAP("Double tap"),
    TWO_FINGER_UP("Two-finger swipe up"),
    TWO_FINGER_DOWN("Two-finger swipe down"),
    PINCH_IN("Pinch in"),
    PINCH_OUT("Pinch out"),
    HOME_BUTTON("Home button on the home screen"),
}

/** What a gesture does. The ones marked [needsAccessibility] go through Umbreon's optional service. */
enum class GestureAction(val title: String, val needsAccessibility: Boolean = false) {
    NONE("Do nothing"),
    OPEN_DRAWER("Open the app drawer"),
    OPEN_SEARCH("Search, with the keyboard open"),
    NOTIFICATIONS("Show notifications", needsAccessibility = true),
    QUICK_SETTINGS("Show quick settings", needsAccessibility = true),
    LOCK_SCREEN("Lock the screen", needsAccessibility = true),
    RECENTS("Show recent apps", needsAccessibility = true),
    UMBREON_SETTINGS("Open Umbreon settings"),
    /** The list of hidden apps, behind the fingerprint/PIN prompt when hidden apps are locked. */
    HIDDEN_APPS("Show hidden apps"),
    LAUNCH_APP("Open an app"),
}

/** One gesture's setting: an action, plus the app to open for [GestureAction.LAUNCH_APP]. */
@Immutable
data class GestureBinding(val action: GestureAction, val app: String? = null) {

    fun serialize(): String = if (app != null) "${action.name}|$app" else action.name

    companion object {
        val NONE = GestureBinding(GestureAction.NONE)

        fun deserialize(value: String?): GestureBinding? {
            if (value.isNullOrBlank()) return null
            val parts = value.split('|', limit = 2)
            val action = runCatching { GestureAction.valueOf(parts[0]) }.getOrNull() ?: return null
            val app = parts.getOrNull(1)?.takeIf { it.isNotBlank() }
            if (action == GestureAction.LAUNCH_APP && app == null) return null
            return GestureBinding(action, if (action == GestureAction.LAUNCH_APP) app else null)
        }

        /** Both swipes open the drawer, as they always have; everything else starts off. */
        val DEFAULTS: Map<GestureType, GestureBinding> = mapOf(
            GestureType.SWIPE_UP to GestureBinding(GestureAction.OPEN_DRAWER),
            GestureType.SWIPE_DOWN to GestureBinding(GestureAction.OPEN_DRAWER),
        )

        fun encode(bindings: Map<GestureType, GestureBinding>): String =
            bindings.entries.joinToString("\n") { (type, binding) -> "${type.name}=${binding.serialize()}" }

        fun decode(text: String?): Map<GestureType, GestureBinding> {
            if (text == null) return DEFAULTS
            val result = LinkedHashMap<GestureType, GestureBinding>()
            for (line in text.split('\n')) {
                val (name, value) = line.split('=', limit = 2).takeIf { it.size == 2 } ?: continue
                val type = runCatching { GestureType.valueOf(name) }.getOrNull() ?: continue
                result[type] = deserialize(value) ?: continue
            }
            return result
        }
    }
}
