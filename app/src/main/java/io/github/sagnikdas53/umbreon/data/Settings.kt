package io.github.sagnikdas53.umbreon.data

import android.annotation.SuppressLint
import android.appwidget.AppWidgetManager
import android.content.Context
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

enum class ThemeMode { SYSTEM, LIGHT, DARK, BLACK }

/** How app icons are masked. SYSTEM keeps whatever shape the device itself uses. */
enum class IconShape { SYSTEM, CIRCLE, ROUNDED, SQUARE }

enum class ClockFormat { SYSTEM, H12, H24 }

/** One hosted app widget: the id handed out by [android.appwidget.AppWidgetHost] and its height. */
@Immutable
data class WidgetEntry(val id: Int, val heightDp: Int) {
    fun serialize(): String = "$id:$heightDp"

    companion object {
        const val MIN_HEIGHT_DP = 56
        const val MAX_HEIGHT_DP = 420
        const val DEFAULT_HEIGHT_DP = 110

        fun deserialize(value: String): WidgetEntry? {
            val parts = value.split(':')
            if (parts.size != 2) return null
            val id = parts[0].toIntOrNull() ?: return null
            val height = parts[1].toIntOrNull() ?: return null
            return WidgetEntry(id, height.coerceIn(MIN_HEIGHT_DP, MAX_HEIGHT_DP))
        }
    }
}

@Immutable
data class UmbreonSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = true,
    val iconShape: IconShape = IconShape.SYSTEM,
    val themedIcons: Boolean = false,
    val iconSizeDp: Int = 52,
    val drawerColumns: Int = 4,
    val showDrawerLabels: Boolean = true,
    val drawerScrimAlpha: Int = 92,
    val openKeyboardInDrawer: Boolean = false,
    val showDock: Boolean = true,
    val dockColumns: Int = 5,
    val showDockLabels: Boolean = false,
    val showClock: Boolean = true,
    val showDate: Boolean = true,
    val clockFormat: ClockFormat = ClockFormat.SYSTEM,
    val favorites: List<String> = emptyList(),
    val hidden: Set<String> = emptySet(),
    val widgets: List<WidgetEntry> = emptyList(),
) {
    val favoriteKeys: List<AppKey> get() = favorites.mapNotNull(AppKey::deserialize)

    fun isFavorite(key: AppKey): Boolean = key.serialize() in favorites
    fun isHidden(key: AppKey): Boolean = key.serialize() in hidden
}

/**
 * Settings live in a single [android.content.SharedPreferences] file, read synchronously once at
 * startup. That keeps the very first frame of the home screen correct: an async store would show
 * the wrong theme for a frame every time the user presses home.
 */
class SettingsRepository(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)

    /**
     * Hosted widget ids, in a file of their own so the backup rules can leave them behind.
     *
     * An [android.appwidget.AppWidgetHost] id means nothing outside the device that handed it
     * out. Restoring one onto a new phone through cloud backup or a device transfer would put a
     * stack of permanently unavailable widgets on the home screen while the new host's real ids
     * went unclaimed, and honouring them properly needs the whole ACTION_APPWIDGET_HOST_RESTORED
     * remapping dance. Keeping them out of the backup is the honest alternative, and it matches
     * [exportJson], which has always omitted them for the same reason.
     */
    private val devicePrefs = context.applicationContext
        .getSharedPreferences(DEVICE_FILE_NAME, Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(read())
    val state: StateFlow<UmbreonSettings> = _state.asStateFlow()

    val current: UmbreonSettings get() = _state.value

    /**
     * The widget id currently being bound or configured, or [AppWidgetManager.INVALID_APPWIDGET_ID].
     *
     * Persisted rather than held in memory because the system's bind dialog and a provider's
     * configuration activity both run in another process and can outlive this one. An id kept only
     * in a field would be forgotten on recreation, and the widget the user just configured would
     * then be pruned as an orphan. Written with `commit` so it is on disk before that other
     * activity starts.
     */
    var pendingWidgetId: Int
        get() = devicePrefs.getInt(KEY_PENDING_WIDGET, AppWidgetManager.INVALID_APPWIDGET_ID)
        set(value) = writePendingWidgetId(value)

    @SuppressLint("ApplySharedPref")
    private fun writePendingWidgetId(value: Int) {
        devicePrefs.edit().putInt(KEY_PENDING_WIDGET, value).commit()
    }

    fun update(transform: (UmbreonSettings) -> UmbreonSettings) {
        val updated = transform(_state.value)
        if (updated == _state.value) return
        write(updated)
        _state.value = updated
    }

    fun toggleFavorite(key: AppKey, limit: Int) = update { settings ->
        val id = key.serialize()
        if (id in settings.favorites) {
            settings.copy(favorites = settings.favorites - id)
        } else {
            settings.copy(favorites = (settings.favorites + id).takeLast(limit))
        }
    }

    /**
     * Dock capacity and the pinned list are one setting, not two: shrinking the dock drops the
     * pins that no longer fit, exactly as pinning past the limit already does.
     *
     * Without this the extra entries stay in [UmbreonSettings.favorites] where nothing shows
     * them -- the dock renders only the first [UmbreonSettings.dockColumns] -- yet
     * [UmbreonSettings.isFavorite] still counts them, so the app menu offers to unpin an app
     * that is not on the dock, and enlarging the dock later brings it back unasked.
     */
    fun setDockColumns(count: Int) = update { settings ->
        val columns = count.coerceIn(MIN_DOCK_COLUMNS, MAX_DOCK_COLUMNS)
        // take, not takeLast: the dock shows the first of them, so this keeps what is on screen.
        settings.copy(dockColumns = columns, favorites = settings.favorites.take(columns))
    }

    fun toggleHidden(key: AppKey) = update { settings ->
        val id = key.serialize()
        if (id in settings.hidden) {
            settings.copy(hidden = settings.hidden - id)
        } else {
            settings.copy(hidden = settings.hidden + id, favorites = settings.favorites - id)
        }
    }

    fun addWidget(id: Int, heightDp: Int = WidgetEntry.DEFAULT_HEIGHT_DP) = update { settings ->
        if (settings.widgets.any { it.id == id }) settings
        else settings.copy(widgets = settings.widgets + WidgetEntry(id, heightDp))
    }

    fun removeWidget(id: Int) = update { settings ->
        settings.copy(widgets = settings.widgets.filterNot { it.id == id })
    }

    fun resizeWidget(id: Int, heightDp: Int) = update { settings ->
        settings.copy(
            widgets = settings.widgets.map {
                if (it.id == id) it.copy(
                    heightDp = heightDp.coerceIn(WidgetEntry.MIN_HEIGHT_DP, WidgetEntry.MAX_HEIGHT_DP)
                ) else it
            }
        )
    }

    fun moveWidget(id: Int, delta: Int) = update { settings ->
        val list = settings.widgets.toMutableList()
        val from = list.indexOfFirst { it.id == id }
        if (from < 0) return@update settings
        val to = (from + delta).coerceIn(0, list.size - 1)
        if (to == from) return@update settings
        list.add(to, list.removeAt(from))
        settings.copy(widgets = list)
    }

    private fun read(): UmbreonSettings {
        val defaults = UmbreonSettings()
        return UmbreonSettings(
            themeMode = prefs.readEnum(KEY_THEME, defaults.themeMode),
            dynamicColor = prefs.getBoolean(KEY_DYNAMIC_COLOR, defaults.dynamicColor),
            iconShape = prefs.readEnum(KEY_ICON_SHAPE, defaults.iconShape),
            themedIcons = prefs.getBoolean(KEY_THEMED_ICONS, defaults.themedIcons),
            iconSizeDp = prefs.getInt(KEY_ICON_SIZE, defaults.iconSizeDp).coerceIn(36, 76),
            drawerColumns = prefs.getInt(KEY_DRAWER_COLUMNS, defaults.drawerColumns).coerceIn(3, 6),
            showDrawerLabels = prefs.getBoolean(KEY_DRAWER_LABELS, defaults.showDrawerLabels),
            drawerScrimAlpha = prefs.getInt(KEY_SCRIM, defaults.drawerScrimAlpha).coerceIn(0, 100),
            openKeyboardInDrawer = prefs.getBoolean(KEY_DRAWER_KEYBOARD, defaults.openKeyboardInDrawer),
            showDock = prefs.getBoolean(KEY_SHOW_DOCK, defaults.showDock),
            dockColumns = prefs.getInt(KEY_DOCK_COLUMNS, defaults.dockColumns)
                .coerceIn(MIN_DOCK_COLUMNS, MAX_DOCK_COLUMNS),
            showDockLabels = prefs.getBoolean(KEY_DOCK_LABELS, defaults.showDockLabels),
            showClock = prefs.getBoolean(KEY_SHOW_CLOCK, defaults.showClock),
            showDate = prefs.getBoolean(KEY_SHOW_DATE, defaults.showDate),
            clockFormat = prefs.readEnum(KEY_CLOCK_FORMAT, defaults.clockFormat),
            favorites = prefs.getString(KEY_FAVORITES, null).orEmpty()
                .split('\n').filter { it.isNotBlank() },
            hidden = prefs.getStringSet(KEY_HIDDEN, emptySet())?.toSet().orEmpty(),
            widgets = devicePrefs.getString(KEY_WIDGETS, null).orEmpty()
                .split('\n').mapNotNull { WidgetEntry.deserialize(it) },
        )
    }

    private fun write(settings: UmbreonSettings) {
        prefs.edit().apply {
            putString(KEY_THEME, settings.themeMode.name)
            putBoolean(KEY_DYNAMIC_COLOR, settings.dynamicColor)
            putString(KEY_ICON_SHAPE, settings.iconShape.name)
            putBoolean(KEY_THEMED_ICONS, settings.themedIcons)
            putInt(KEY_ICON_SIZE, settings.iconSizeDp)
            putInt(KEY_DRAWER_COLUMNS, settings.drawerColumns)
            putBoolean(KEY_DRAWER_LABELS, settings.showDrawerLabels)
            putInt(KEY_SCRIM, settings.drawerScrimAlpha)
            putBoolean(KEY_DRAWER_KEYBOARD, settings.openKeyboardInDrawer)
            putBoolean(KEY_SHOW_DOCK, settings.showDock)
            putInt(KEY_DOCK_COLUMNS, settings.dockColumns)
            putBoolean(KEY_DOCK_LABELS, settings.showDockLabels)
            putBoolean(KEY_SHOW_CLOCK, settings.showClock)
            putBoolean(KEY_SHOW_DATE, settings.showDate)
            putString(KEY_CLOCK_FORMAT, settings.clockFormat.name)
            putString(KEY_FAVORITES, settings.favorites.joinToString("\n"))
            putStringSet(KEY_HIDDEN, settings.hidden)
        }.apply()

        devicePrefs.edit()
            .putString(KEY_WIDGETS, settings.widgets.joinToString("\n") { it.serialize() })
            .apply()
    }

    /** Everything except hosted widget ids, which are meaningless on another device. */
    fun exportJson(): String = JSONObject().apply {
        put("version", 1)
        put("theme", current.themeMode.name)
        put("dynamicColor", current.dynamicColor)
        put("iconShape", current.iconShape.name)
        put("themedIcons", current.themedIcons)
        put("iconSizeDp", current.iconSizeDp)
        put("drawerColumns", current.drawerColumns)
        put("showDrawerLabels", current.showDrawerLabels)
        put("drawerScrimAlpha", current.drawerScrimAlpha)
        put("openKeyboardInDrawer", current.openKeyboardInDrawer)
        put("showDock", current.showDock)
        put("dockColumns", current.dockColumns)
        put("showDockLabels", current.showDockLabels)
        put("showClock", current.showClock)
        put("showDate", current.showDate)
        put("clockFormat", current.clockFormat.name)
        put("favorites", JSONArray(current.favorites))
        put("hidden", JSONArray(current.hidden.toList()))
    }.toString(2)

    fun importJson(text: String): Boolean = runCatching {
        val json = JSONObject(text)
        update { settings ->
            val dockColumns = json.optInt("dockColumns", settings.dockColumns)
                .coerceIn(MIN_DOCK_COLUMNS, MAX_DOCK_COLUMNS)
            settings.copy(
                themeMode = json.readEnum("theme", settings.themeMode),
                dynamicColor = json.optBoolean("dynamicColor", settings.dynamicColor),
                iconShape = json.readEnum("iconShape", settings.iconShape),
                themedIcons = json.optBoolean("themedIcons", settings.themedIcons),
                iconSizeDp = json.optInt("iconSizeDp", settings.iconSizeDp).coerceIn(36, 76),
                drawerColumns = json.optInt("drawerColumns", settings.drawerColumns).coerceIn(3, 6),
                showDrawerLabels = json.optBoolean("showDrawerLabels", settings.showDrawerLabels),
                drawerScrimAlpha = json.optInt("drawerScrimAlpha", settings.drawerScrimAlpha).coerceIn(0, 100),
                openKeyboardInDrawer = json.optBoolean("openKeyboardInDrawer", settings.openKeyboardInDrawer),
                showDock = json.optBoolean("showDock", settings.showDock),
                dockColumns = dockColumns,
                showDockLabels = json.optBoolean("showDockLabels", settings.showDockLabels),
                showClock = json.optBoolean("showClock", settings.showClock),
                showDate = json.optBoolean("showDate", settings.showDate),
                clockFormat = json.readEnum("clockFormat", settings.clockFormat),
                // A present but empty array is a real value: a backup taken with nothing pinned
                // has to be able to clear the favorites it is restored over. Trimmed to the
                // imported dock size for the same reason as setDockColumns -- neither a backup
                // nor a hand-edited file may restore more pins than the dock will show.
                favorites = (json.optJSONArray("favorites")?.toStringList() ?: settings.favorites)
                    .take(dockColumns),
                hidden = json.optJSONArray("hidden")?.toStringList()?.toSet() ?: settings.hidden,
            )
        }
        true
    }.getOrDefault(false)

    private companion object {
        const val MIN_DOCK_COLUMNS = 3
        const val MAX_DOCK_COLUMNS = 6
        const val FILE_NAME = "umbreon_settings"
        const val DEVICE_FILE_NAME = "umbreon_device"
        const val KEY_THEME = "theme_mode"
        const val KEY_DYNAMIC_COLOR = "dynamic_color"
        const val KEY_ICON_SHAPE = "icon_shape"
        const val KEY_THEMED_ICONS = "themed_icons"
        const val KEY_ICON_SIZE = "icon_size_dp"
        const val KEY_DRAWER_COLUMNS = "drawer_columns"
        const val KEY_DRAWER_LABELS = "drawer_labels"
        const val KEY_SCRIM = "drawer_scrim"
        const val KEY_DRAWER_KEYBOARD = "drawer_keyboard"
        const val KEY_SHOW_DOCK = "show_dock"
        const val KEY_DOCK_COLUMNS = "dock_columns"
        const val KEY_DOCK_LABELS = "dock_labels"
        const val KEY_SHOW_CLOCK = "show_clock"
        const val KEY_SHOW_DATE = "show_date"
        const val KEY_CLOCK_FORMAT = "clock_format"
        const val KEY_FAVORITES = "favorites"
        const val KEY_HIDDEN = "hidden"
        const val KEY_WIDGETS = "widgets"
        const val KEY_PENDING_WIDGET = "pending_widget"
    }
}

private inline fun <reified E : Enum<E>> android.content.SharedPreferences.readEnum(key: String, fallback: E): E {
    val name = getString(key, null) ?: return fallback
    return runCatching { enumValueOf<E>(name) }.getOrDefault(fallback)
}

private inline fun <reified E : Enum<E>> JSONObject.readEnum(key: String, fallback: E): E {
    val name = optString(key, "").ifBlank { return fallback }
    return runCatching { enumValueOf<E>(name) }.getOrDefault(fallback)
}

private fun JSONArray.toStringList(): List<String> =
    (0 until length()).mapNotNull { optString(it, null)?.takeIf { value -> value.isNotBlank() } }
