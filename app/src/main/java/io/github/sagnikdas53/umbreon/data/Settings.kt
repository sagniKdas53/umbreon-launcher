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

/** Where the launcher's colours come from: the wallpaper (Android 12+), Umbreon's gold, or a colour the person picked. */
enum class ColorSource { WALLPAPER, UMBREON, CUSTOM }

/** How app icons are masked. SYSTEM keeps whatever shape the device itself uses. */
enum class IconShape { SYSTEM, CIRCLE, ROUNDED, SQUARE }

enum class ClockFormat { SYSTEM, H12, H24 }

/**
 * How apps open from home and how home comes back: the device's own animation (a zoom from the
 * icon on open, usually a slide back), a quick fade, or an instant cut.
 */
enum class AppTransition { SYSTEM, FADE, NONE }

/** Where the home screen's search bar sits: above the clock, or just above the dock. */
enum class SearchBarPosition { TOP, BOTTOM }

enum class DrawerLayout { GRID, LIST }

enum class BadgeStyle { DOT, COUNT }

/** What the keyboard's enter key does in the drawer's search box. */
enum class EnterAction { OPEN_FIRST, CLOSE_KEYBOARD }

/** How far an app is hidden: not at all, from the drawer only, or from search as well. */
enum class HideLevel { NONE, DRAWER, EVERYWHERE }

/**
 * One hosted app widget: the id handed out by [android.appwidget.AppWidgetHost], and where it sits
 * on the home grid. A widget with no page yet ([placed] false) was just added, or comes from the
 * old stacked layout, and is given a spot by the home screen, which knows how big a cell is.
 * [heightDp] is only kept from the old layout, to size such a widget the first time.
 */
@Immutable
data class WidgetEntry(
    val id: Int,
    val heightDp: Int = DEFAULT_HEIGHT_DP,
    val page: Int = -1,
    val x: Int = 0,
    val y: Int = 0,
    val w: Int = 0,
    val h: Int = 0,
) {
    val placed: Boolean get() = page >= 0 && w > 0 && h > 0
    val cells: Cells get() = Cells(page, x, y, w, h)

    fun serialize(): String = if (placed) "$id:$heightDp:$page:$x:$y:$w:$h" else "$id:$heightDp"

    companion object {
        const val MIN_HEIGHT_DP = 56
        const val MAX_HEIGHT_DP = 420
        const val DEFAULT_HEIGHT_DP = 110

        fun deserialize(value: String): WidgetEntry? {
            val parts = value.split(':').map { it.toIntOrNull() ?: return null }
            if (parts.size != 2 && parts.size != 7) return null
            val entry = WidgetEntry(parts[0], parts[1].coerceIn(MIN_HEIGHT_DP, MAX_HEIGHT_DP))
            if (parts.size == 2) return entry
            return entry.copy(page = parts[2], x = parts[3], y = parts[4], w = parts[5], h = parts[6])
                .takeIf { it.placed && it.x >= 0 && it.y >= 0 } ?: entry
        }
    }
}

@Immutable
data class UmbreonSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val colorSource: ColorSource = ColorSource.WALLPAPER,
    /** ARGB seed for [ColorSource.CUSTOM]. Defaults to Umbreon's ring gold. */
    val customColor: Int = 0xFFF2C94C.toInt(),
    val iconShape: IconShape = IconShape.SYSTEM,
    val themedIcons: Boolean = false,
    val iconSizeDp: Int = 52,
    val drawerColumns: Int = 4,
    val showDrawerLabels: Boolean = true,
    val drawerScrimAlpha: Int = 92,
    val openKeyboardInDrawer: Boolean = false,
    val drawerLayout: DrawerLayout = DrawerLayout.GRID,
    val showDrawerIndex: Boolean = true,
    /**
     * Whether apps hidden from the drawer only ([searchableHidden]) turn up in search. Off, no
     * hidden app shows in search at all. Apps hidden from search too never show either way.
     */
    val searchHiddenApps: Boolean = true,
    /** Apps hidden from search as well as the drawer need the owner's fingerprint or PIN first. */
    val lockHiddenApps: Boolean = false,
    /** Show Android 15's Private Space at the end of the drawer; off, only searching finds it. */
    val showPrivateSpace: Boolean = true,
    val enterAction: EnterAction = EnterAction.OPEN_FIRST,
    /** Count launches on this device to offer frequently used apps. Off until turned on. */
    val trackUsage: Boolean = false,
    val searchSystemSettings: Boolean = true,
    val searchCalculator: Boolean = true,
    /** Actions inside apps ("New tab", "Compose"), from the shortcuts apps publish on the device. */
    val searchAppShortcuts: Boolean = true,
    /** Offer to open the dialer when the query is a phone number. */
    val searchDial: Boolean = true,
    /** Needs READ_CONTACTS. Matches are shown on screen only; nothing is stored or sent. */
    val searchContacts: Boolean = false,
    val gestures: Map<GestureType, GestureBinding> = GestureBinding.DEFAULTS,
    /** Package of the chosen third-party icon pack, or null for the apps' own icons. */
    val iconPack: String? = null,
    /** App key -> `packPackage/drawableName`, set from the long-press menu. */
    val iconOverrides: Map<String, String> = emptyMap(),
    /** App key -> the name the person gave it. */
    val labelOverrides: Map<String, String> = emptyMap(),
    /** Unread badges from the optional notification listener. Off until turned on. */
    val badges: Boolean = false,
    val badgeStyle: BadgeStyle = BadgeStyle.DOT,
    /** Dock folders by id. A folder is on the dock when `folder:<id>` is in [favorites]. */
    val folders: Map<String, Folder> = emptyMap(),
    val folderShape: FolderShape = FolderShape.SQUIRCLE,
    val sortFolders: Boolean = false,
    /** Blocks pinning, folder edits and widget changes until switched off. */
    val lockLayout: Boolean = false,
    val homeSearchBar: Boolean = false,
    val searchBarPosition: SearchBarPosition = SearchBarPosition.BOTTOM,
    val dockBackgroundAlpha: Int = 0,
    val markNewApps: Boolean = true,
    val appTransition: AppTransition = AppTransition.FADE,
    /** Shortcuts other apps pinned to Umbreon, as [PinnedShortcut.serialize] strings. */
    val pinnedShortcuts: List<String> = emptyList(),
    val showDock: Boolean = true,
    val dockColumns: Int = 5,
    val showDockLabels: Boolean = false,
    val homeColumns: Int = 4,
    val homeRows: Int = 5,
    val showHomeLabels: Boolean = true,
    val showClock: Boolean = true,
    val showDate: Boolean = true,
    val clockFormat: ClockFormat = ClockFormat.SYSTEM,
    val favorites: List<String> = emptyList(),
    /** Out of the drawer (and the dock). Unless also in [searchableHidden], out of search too. */
    val hidden: Set<String> = emptySet(),
    /** The hidden apps that can still be found by name: hidden from the drawer only. */
    val searchableHidden: Set<String> = emptySet(),
    val widgets: List<WidgetEntry> = emptyList(),
    /** Apps placed on the home pages. Widgets carry their own place, in [widgets]. */
    val homeApps: List<HomeApp> = emptyList(),
) {
    val favoriteKeys: List<AppKey> get() = favorites.mapNotNull(AppKey::deserialize)

    fun isFavorite(key: AppKey): Boolean = key.serialize() in favorites
    fun isHidden(key: AppKey): Boolean = key.serialize() in hidden

    /** Hidden from search as well as the drawer: the apps the lock protects. */
    fun isHiddenFromSearch(key: AppKey): Boolean = isHiddenFromSearch(key.serialize())
    fun isHiddenFromSearch(id: String): Boolean = id in hidden && id !in searchableHidden

    /** Whether search may list [key] right now. */
    fun searchable(key: AppKey): Boolean {
        val id = key.serialize()
        return id !in hidden || (searchHiddenApps && id in searchableHidden)
    }

    /** The ids of apps hidden from search as well as the drawer. */
    val hiddenFromSearch: Set<String> get() = if (searchableHidden.isEmpty()) hidden else hidden - searchableHidden

    /** The dock folder holding [key], if any. */
    fun folderOf(key: AppKey): String? {
        val id = key.serialize()
        return folders.entries.firstOrNull { id in it.value.apps }?.key
    }

    fun gesture(type: GestureType): GestureBinding = gestures[type] ?: GestureBinding.NONE

    /**
     * Folders exist only while they are on the dock, and never hold a hidden app. Applied after
     * every change, so unpinning, a smaller dock, pinning past the limit, hiding an app or an
     * import can never leave a folder that nothing shows but that still claims its apps.
     */
    fun withConsistentFolders(): UmbreonSettings {
        if (!hidden.containsAll(searchableHidden)) return copy(searchableHidden = searchableHidden intersect hidden).withConsistentFolders()
        val kept = folders
            .filterKeys { Folder.dockId(it) in favorites }
            .mapValues { (_, folder) ->
                if (folder.apps.none { it in hidden }) folder else folder.copy(apps = folder.apps.filterNot { it in hidden })
            }
        return if (kept == folders) this else copy(folders = kept)
    }
}

/**
 * Settings live in a single [android.content.SharedPreferences] file, read synchronously once at
 * startup. That keeps the very first frame of the home screen correct: an async store would show
 * the wrong theme for a frame every time the user presses home.
 */
class SettingsRepository(context: Context) {

    private val appContext = context.applicationContext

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

    /**
     * The widget id an "add to home screen" request from another app is waiting to bind, kept apart
     * from [pendingWidgetId] so the two flows never release each other's id, and persisted so the
     * home screen's orphan cleanup leaves it alone while the system's bind dialog is up.
     */
    var pendingPinWidgetId: Int
        get() = devicePrefs.getInt(KEY_PENDING_PIN_WIDGET, AppWidgetManager.INVALID_APPWIDGET_ID)
        @SuppressLint("ApplySharedPref")
        set(value) {
            devicePrefs.edit().putInt(KEY_PENDING_PIN_WIDGET, value).commit()
        }

    @SuppressLint("ApplySharedPref")
    private fun writePendingWidgetId(value: Int) {
        devicePrefs.edit().putInt(KEY_PENDING_WIDGET, value).commit()
    }

    // Synchronized because restore and automatic backup call this from a background thread while
    // the UI may be editing too; without it one read-modify-write could drop the other's change.
    @Synchronized
    fun update(transform: (UmbreonSettings) -> UmbreonSettings) {
        val updated = HomeLayout.normalize(transform(_state.value).withConsistentFolders())
        if (updated == _state.value) return
        write(updated)
        _state.value = updated
    }

    fun toggleFavorite(key: AppKey, limit: Int) = update { settings ->
        val id = key.serialize()
        if (id in settings.favorites) {
            settings.copy(favorites = settings.favorites - id)
        } else {
            // An app lives in one place on the dock, so pinning it takes it out of any folder.
            settings.copy(
                favorites = (settings.favorites + id).takeLast(limit),
                folders = settings.folders.mapValues { (_, f) -> if (id in f.apps) f.copy(apps = f.apps - id) else f },
            )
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

    /** Puts [key] into folder [folderId], creating it on the dock (if there is room) when new. */
    fun addToFolder(key: AppKey, folderId: String?, newName: String = "Folder") = update { settings ->
        val app = key.serialize()
        // An app lives in one place on the dock: out of any other folder and off the dock itself.
        val cleaned = settings.folders.mapValues { (_, f) -> f.copy(apps = f.apps - app) }
        val favorites = settings.favorites - app
        if (folderId != null && folderId in cleaned) {
            val folder = cleaned.getValue(folderId)
            settings.copy(folders = cleaned + (folderId to folder.copy(apps = folder.apps + app)), favorites = favorites)
        } else {
            if (favorites.size >= settings.dockColumns) return@update settings
            val id = System.currentTimeMillis().toString(36)
            settings.copy(
                folders = cleaned + (id to Folder(newName, listOf(app))),
                favorites = favorites + Folder.dockId(id),
            )
        }
    }

    fun removeFromFolder(key: AppKey) = update { settings ->
        val app = key.serialize()
        settings.copy(folders = settings.folders.mapValues { (_, f) -> f.copy(apps = f.apps - app) })
    }

    fun renameFolder(folderId: String, name: String) = update { settings ->
        val folder = settings.folders[folderId] ?: return@update settings
        settings.copy(folders = settings.folders + (folderId to folder.copy(name = name.trim().ifBlank { "Folder" })))
    }

    /** Removes the folder from the dock. The apps themselves stay in the drawer. */
    fun deleteFolder(folderId: String) = update { settings ->
        settings.copy(folders = settings.folders - folderId, favorites = settings.favorites - Folder.dockId(folderId))
    }

    fun toggleHidden(key: AppKey) = setHidden(key, if (key.serialize() in state.value.hidden) HideLevel.NONE else HideLevel.EVERYWHERE)

    /** Shows [key] again, hides it from the drawer only, or hides it from search too. */
    fun setHidden(key: AppKey, level: HideLevel) = update { settings ->
        val id = key.serialize()
        when (level) {
            HideLevel.NONE -> settings.copy(hidden = settings.hidden - id, searchableHidden = settings.searchableHidden - id)
            HideLevel.DRAWER -> settings.copy(
                hidden = settings.hidden + id,
                searchableHidden = settings.searchableHidden + id,
                favorites = settings.favorites - id,
            )
            HideLevel.EVERYWHERE -> settings.copy(
                hidden = settings.hidden + id,
                searchableHidden = settings.searchableHidden - id,
                favorites = settings.favorites - id,
            )
        }
    }

    fun addWidget(id: Int, heightDp: Int = WidgetEntry.DEFAULT_HEIGHT_DP) = update { settings ->
        if (settings.widgets.any { it.id == id }) settings
        else settings.copy(widgets = settings.widgets + WidgetEntry(id, heightDp))
    }

    fun removeWidget(id: Int) = update { settings ->
        settings.copy(widgets = settings.widgets.filterNot { it.id == id })
    }

    /**
     * Puts widget [id] at [cells], if that spot is free. Returns whether it moved: a drop or a
     * resize onto something else is refused rather than shuffling other items around.
     */
    fun placeWidget(id: Int, cells: Cells): Boolean {
        var ok = false
        update { settings ->
            val taken = HomeLayout.occupied(settings, cells.page, exceptWidget = id)
            if (!HomeLayout.isFree(cells, taken, settings.homeColumns, settings.homeRows)) return@update settings
            ok = true
            settings.copy(
                widgets = settings.widgets.map {
                    if (it.id == id) it.copy(page = cells.page, x = cells.x, y = cells.y, w = cells.w, h = cells.h) else it
                }
            )
        }
        return ok
    }

    /**
     * Puts the app at the free cell nearest ([x], [y]) on [page]: a new home icon, or the same
     * one moved. Returns false when that page is full.
     */
    fun placeHomeApp(key: AppKey, page: Int, x: Int, y: Int): Boolean {
        var ok = false
        update { settings ->
            val id = key.serialize()
            val taken = HomeLayout.occupied(settings, page, exceptApp = id)
            val spot = HomeLayout.findSpot(taken, page, 1, 1, settings.homeColumns, settings.homeRows, x, y)
                ?: return@update settings
            ok = true
            settings.copy(homeApps = settings.homeApps.filterNot { it.key == id } + HomeApp(id, spot.page, spot.x, spot.y))
        }
        return ok
    }

    /** Adds the app to the first free cell, from the first page on, opening a new page if all are full. */
    fun addHomeApp(key: AppKey) = update { settings ->
        val id = key.serialize()
        if (settings.homeApps.any { it.key == id }) return@update settings
        val spot = generateSequence(0) { it + 1 }.firstNotNullOf { page ->
            HomeLayout.findSpot(HomeLayout.occupied(settings, page), page, 1, 1, settings.homeColumns, settings.homeRows)
        }
        settings.copy(homeApps = settings.homeApps + HomeApp(id, spot.page, spot.x, spot.y))
    }

    fun removeHomeApp(key: AppKey) = update { settings ->
        settings.copy(homeApps = settings.homeApps.filterNot { it.key == key.serialize() })
    }

    /** Frees the home cells of an uninstalled app, so its empty spot and page do not linger. */
    fun forgetUninstalled(packageName: String, userSerial: Long) = update { settings ->
        settings.copy(
            homeApps = settings.homeApps.filterNot { app ->
                AppKey.deserialize(app.key)?.let { it.packageName == packageName && it.userSerial == userSerial } == true
            },
        )
    }

    /**
     * Pins [key] to the dock at [index], or moves it there if it is already pinned. Returns false
     * when the dock is full.
     */
    fun pinToDock(key: AppKey, index: Int): Boolean {
        var ok = false
        update { settings ->
            val id = key.serialize()
            val rest = settings.favorites - id
            if (rest.size >= settings.dockColumns) return@update settings
            ok = true
            val list = rest.toMutableList().apply { add(index.coerceIn(0, size), id) }
            settings.copy(
                favorites = list,
                // One place on the dock: out of any dock folder it was in.
                folders = settings.folders.mapValues { (_, f) -> if (id in f.apps) f.copy(apps = f.apps - id) else f },
            )
        }
        return ok
    }

    private fun read(): UmbreonSettings {
        val defaults = UmbreonSettings()
        val hidden = prefs.getStringSet(KEY_HIDDEN, emptySet())?.toSet().orEmpty()
        // Settings written before hiding had two levels have no per-app search set yet.
        val migrated = prefs.contains(KEY_SEARCHABLE_HIDDEN)
        return UmbreonSettings(
            themeMode = prefs.readEnum(KEY_THEME, defaults.themeMode),
            // Before the palette choice there was one switch: on meant the wallpaper's colours.
            colorSource = if (prefs.contains(KEY_COLOR_SOURCE)) prefs.readEnum(KEY_COLOR_SOURCE, defaults.colorSource)
            else if (prefs.getBoolean(KEY_DYNAMIC_COLOR, true)) ColorSource.WALLPAPER else ColorSource.UMBREON,
            customColor = prefs.getInt(KEY_CUSTOM_COLOR, defaults.customColor),
            iconShape = prefs.readEnum(KEY_ICON_SHAPE, defaults.iconShape),
            themedIcons = prefs.getBoolean(KEY_THEMED_ICONS, defaults.themedIcons),
            iconSizeDp = prefs.getInt(KEY_ICON_SIZE, defaults.iconSizeDp).coerceIn(36, 76),
            drawerColumns = prefs.getInt(KEY_DRAWER_COLUMNS, defaults.drawerColumns).coerceIn(3, 6),
            showDrawerLabels = prefs.getBoolean(KEY_DRAWER_LABELS, defaults.showDrawerLabels),
            drawerScrimAlpha = prefs.getInt(KEY_SCRIM, defaults.drawerScrimAlpha).coerceIn(0, 100),
            openKeyboardInDrawer = prefs.getBoolean(KEY_DRAWER_KEYBOARD, defaults.openKeyboardInDrawer),
            drawerLayout = prefs.readEnum(KEY_DRAWER_LAYOUT, defaults.drawerLayout),
            showDrawerIndex = prefs.getBoolean(KEY_DRAWER_INDEX, defaults.showDrawerIndex),
            searchHiddenApps = if (migrated) prefs.getBoolean(KEY_SEARCH_HIDDEN, defaults.searchHiddenApps) else true,
            lockHiddenApps = prefs.getBoolean(KEY_LOCK_HIDDEN, defaults.lockHiddenApps),
            showPrivateSpace = prefs.getBoolean(KEY_SHOW_PRIVATE_SPACE, defaults.showPrivateSpace),
            enterAction = prefs.readEnum(KEY_ENTER_ACTION, defaults.enterAction),
            trackUsage = prefs.getBoolean(KEY_TRACK_USAGE, defaults.trackUsage),
            searchSystemSettings = prefs.getBoolean(KEY_SEARCH_SETTINGS, defaults.searchSystemSettings),
            searchCalculator = prefs.getBoolean(KEY_SEARCH_CALCULATOR, defaults.searchCalculator),
            searchAppShortcuts = prefs.getBoolean(KEY_SEARCH_APP_SHORTCUTS, defaults.searchAppShortcuts),
            searchDial = prefs.getBoolean(KEY_SEARCH_DIAL, defaults.searchDial),
            searchContacts = prefs.getBoolean(KEY_SEARCH_CONTACTS, defaults.searchContacts),
            gestures = GestureBinding.decode(prefs.getString(KEY_GESTURES, null)),
            iconPack = prefs.getString(KEY_ICON_PACK, null)?.takeIf { it.isNotBlank() },
            iconOverrides = decodeMap(prefs.getString(KEY_ICON_OVERRIDES, null)),
            labelOverrides = decodeMap(prefs.getString(KEY_LABEL_OVERRIDES, null)),
            badges = prefs.getBoolean(KEY_BADGES, defaults.badges),
            badgeStyle = prefs.readEnum(KEY_BADGE_STYLE, defaults.badgeStyle),
            folders = Folder.decode(prefs.getString(KEY_FOLDERS, null)),
            folderShape = prefs.readEnum(KEY_FOLDER_SHAPE, defaults.folderShape),
            sortFolders = prefs.getBoolean(KEY_SORT_FOLDERS, defaults.sortFolders),
            lockLayout = prefs.getBoolean(KEY_LOCK_LAYOUT, defaults.lockLayout),
            homeSearchBar = prefs.getBoolean(KEY_HOME_SEARCH, defaults.homeSearchBar),
            searchBarPosition = prefs.readEnum(KEY_SEARCH_BAR_POSITION, defaults.searchBarPosition),
            dockBackgroundAlpha = prefs.getInt(KEY_DOCK_ALPHA, defaults.dockBackgroundAlpha).coerceIn(0, 100),
            markNewApps = prefs.getBoolean(KEY_MARK_NEW, defaults.markNewApps),
            appTransition = prefs.readEnum(KEY_APP_TRANSITION, defaults.appTransition),
            pinnedShortcuts = prefs.getString(KEY_PINNED_SHORTCUTS, null).orEmpty().split('\n').filter { it.isNotBlank() },
            showDock = prefs.getBoolean(KEY_SHOW_DOCK, defaults.showDock),
            dockColumns = prefs.getInt(KEY_DOCK_COLUMNS, defaults.dockColumns)
                .coerceIn(MIN_DOCK_COLUMNS, MAX_DOCK_COLUMNS),
            showDockLabels = prefs.getBoolean(KEY_DOCK_LABELS, defaults.showDockLabels),
            homeColumns = prefs.getInt(KEY_HOME_COLUMNS, defaults.homeColumns).coerceIn(HomeLayout.MIN_COLUMNS, HomeLayout.MAX_COLUMNS),
            homeRows = prefs.getInt(KEY_HOME_ROWS, defaults.homeRows).coerceIn(HomeLayout.MIN_ROWS, HomeLayout.MAX_ROWS),
            showHomeLabels = prefs.getBoolean(KEY_SHOW_HOME_LABELS, defaults.showHomeLabels),
            showClock = prefs.getBoolean(KEY_SHOW_CLOCK, defaults.showClock),
            showDate = prefs.getBoolean(KEY_SHOW_DATE, defaults.showDate),
            clockFormat = prefs.readEnum(KEY_CLOCK_FORMAT, defaults.clockFormat),
            favorites = prefs.getString(KEY_FAVORITES, null).orEmpty()
                .split('\n').filter { it.isNotBlank() },
            hidden = hidden,
            searchableHidden = if (migrated) {
                prefs.getStringSet(KEY_SEARCHABLE_HIDDEN, emptySet())?.toSet().orEmpty() intersect hidden
            } else if (prefs.getBoolean(KEY_SEARCH_HIDDEN, false) && !prefs.getBoolean(KEY_LOCK_HIDDEN, false)) {
                // Before hiding had two levels, one switch let every hidden app be searched for.
                // Keep each app findable exactly as it was: all of them, or none. If the lock was on,
                // search only showed them after unlocking, so they stay at the protected level.
                hidden
            } else {
                emptySet()
            },
            widgets = devicePrefs.getString(KEY_WIDGETS, null).orEmpty()
                .split('\n').mapNotNull { WidgetEntry.deserialize(it) },
            homeApps = prefs.getString(KEY_HOME_APPS, null).orEmpty()
                .split('\n').mapNotNull { HomeApp.deserialize(it) },
        )
    }

    private fun write(settings: UmbreonSettings) {
        prefs.edit().apply {
            putString(KEY_THEME, settings.themeMode.name)
            putString(KEY_COLOR_SOURCE, settings.colorSource.name)
            putInt(KEY_CUSTOM_COLOR, settings.customColor)
            putString(KEY_ICON_SHAPE, settings.iconShape.name)
            putBoolean(KEY_THEMED_ICONS, settings.themedIcons)
            putInt(KEY_ICON_SIZE, settings.iconSizeDp)
            putInt(KEY_DRAWER_COLUMNS, settings.drawerColumns)
            putBoolean(KEY_DRAWER_LABELS, settings.showDrawerLabels)
            putInt(KEY_SCRIM, settings.drawerScrimAlpha)
            putBoolean(KEY_DRAWER_KEYBOARD, settings.openKeyboardInDrawer)
            putString(KEY_DRAWER_LAYOUT, settings.drawerLayout.name)
            putBoolean(KEY_DRAWER_INDEX, settings.showDrawerIndex)
            putBoolean(KEY_SEARCH_HIDDEN, settings.searchHiddenApps)
            putBoolean(KEY_LOCK_HIDDEN, settings.lockHiddenApps)
            putBoolean(KEY_SHOW_PRIVATE_SPACE, settings.showPrivateSpace)
            putString(KEY_ENTER_ACTION, settings.enterAction.name)
            putBoolean(KEY_TRACK_USAGE, settings.trackUsage)
            putBoolean(KEY_SEARCH_SETTINGS, settings.searchSystemSettings)
            putBoolean(KEY_SEARCH_CALCULATOR, settings.searchCalculator)
            putBoolean(KEY_SEARCH_APP_SHORTCUTS, settings.searchAppShortcuts)
            putBoolean(KEY_SEARCH_DIAL, settings.searchDial)
            putBoolean(KEY_SEARCH_CONTACTS, settings.searchContacts)
            putString(KEY_GESTURES, GestureBinding.encode(settings.gestures))
            putString(KEY_ICON_PACK, settings.iconPack)
            putString(KEY_ICON_OVERRIDES, encodeMap(settings.iconOverrides))
            putString(KEY_LABEL_OVERRIDES, encodeMap(settings.labelOverrides))
            putBoolean(KEY_BADGES, settings.badges)
            putString(KEY_BADGE_STYLE, settings.badgeStyle.name)
            putString(KEY_FOLDERS, Folder.encode(settings.folders))
            putString(KEY_FOLDER_SHAPE, settings.folderShape.name)
            putBoolean(KEY_SORT_FOLDERS, settings.sortFolders)
            putBoolean(KEY_LOCK_LAYOUT, settings.lockLayout)
            putBoolean(KEY_HOME_SEARCH, settings.homeSearchBar)
            putString(KEY_SEARCH_BAR_POSITION, settings.searchBarPosition.name)
            putInt(KEY_DOCK_ALPHA, settings.dockBackgroundAlpha)
            putBoolean(KEY_MARK_NEW, settings.markNewApps)
            putString(KEY_APP_TRANSITION, settings.appTransition.name)
            putString(KEY_PINNED_SHORTCUTS, settings.pinnedShortcuts.joinToString("\n"))
            putBoolean(KEY_SHOW_DOCK, settings.showDock)
            putInt(KEY_DOCK_COLUMNS, settings.dockColumns)
            putBoolean(KEY_DOCK_LABELS, settings.showDockLabels)
            putInt(KEY_HOME_COLUMNS, settings.homeColumns)
            putInt(KEY_HOME_ROWS, settings.homeRows)
            putBoolean(KEY_SHOW_HOME_LABELS, settings.showHomeLabels)
            putBoolean(KEY_SHOW_CLOCK, settings.showClock)
            putBoolean(KEY_SHOW_DATE, settings.showDate)
            putString(KEY_CLOCK_FORMAT, settings.clockFormat.name)
            putString(KEY_FAVORITES, settings.favorites.joinToString("\n"))
            putStringSet(KEY_HIDDEN, settings.hidden)
            putStringSet(KEY_SEARCHABLE_HIDDEN, settings.searchableHidden)
            putString(KEY_HOME_APPS, settings.homeApps.joinToString("\n") { it.serialize() })
        }.apply()

        devicePrefs.edit()
            .putString(KEY_WIDGETS, settings.widgets.joinToString("\n") { it.serialize() })
            .apply()
    }

    /** Everything except hosted widget ids, which are meaningless on another device. */
    fun exportJson(): String = JSONObject().apply {
        put("format", "umbreon-settings")
        put("version", EXPORT_VERSION)
        put("exportedAt", System.currentTimeMillis())
        put("theme", current.themeMode.name)
        put("colorSource", current.colorSource.name)
        put("customColor", current.customColor)
        put("iconShape", current.iconShape.name)
        put("themedIcons", current.themedIcons)
        put("iconSizeDp", current.iconSizeDp)
        put("drawerColumns", current.drawerColumns)
        put("showDrawerLabels", current.showDrawerLabels)
        put("drawerScrimAlpha", current.drawerScrimAlpha)
        put("openKeyboardInDrawer", current.openKeyboardInDrawer)
        put("drawerLayout", current.drawerLayout.name)
        put("showDrawerIndex", current.showDrawerIndex)
        put("searchHiddenApps", current.searchHiddenApps)
        put("lockHiddenApps", current.lockHiddenApps)
        put("showPrivateSpace", current.showPrivateSpace)
        put("enterAction", current.enterAction.name)
        put("trackUsage", current.trackUsage)
        put("searchSystemSettings", current.searchSystemSettings)
        put("searchCalculator", current.searchCalculator)
        put("searchAppShortcuts", current.searchAppShortcuts)
        put("searchDial", current.searchDial)
        put("searchContacts", current.searchContacts)
        put("gestures", GestureBinding.encode(current.gestures))
        put("iconPack", current.iconPack ?: "")
        put("iconOverrides", JSONObject(current.iconOverrides))
        // Icons made from a picture live in private storage, so the small PNGs travel with the file.
        put("iconPictures", JSONObject(CustomIcons.export(appContext, current.iconOverrides.values)))
        put("labelOverrides", JSONObject(current.labelOverrides))
        put("badges", current.badges)
        put("badgeStyle", current.badgeStyle.name)
        put("folders", JSONObject(Folder.encode(current.folders)))
        put("folderShape", current.folderShape.name)
        put("sortFolders", current.sortFolders)
        put("lockLayout", current.lockLayout)
        put("homeSearchBar", current.homeSearchBar)
        put("searchBarPosition", current.searchBarPosition.name)
        put("dockBackgroundAlpha", current.dockBackgroundAlpha)
        put("markNewApps", current.markNewApps)
        put("appTransition", current.appTransition.name)
        put("showDock", current.showDock)
        put("dockColumns", current.dockColumns)
        put("showDockLabels", current.showDockLabels)
        put("homeColumns", current.homeColumns)
        put("homeRows", current.homeRows)
        put("showHomeLabels", current.showHomeLabels)
        put("showClock", current.showClock)
        put("showDate", current.showDate)
        put("clockFormat", current.clockFormat.name)
        put("favorites", JSONArray(current.favorites))
        put("hidden", JSONArray(current.hidden.toList()))
        put("searchableHidden", JSONArray(current.searchableHidden.toList()))
        put("homeApps", JSONArray(current.homeApps.map { it.serialize() }))
    }.toString(2)

    fun importJson(text: String): Boolean = runCatching {
        val json = migrate(JSONObject(text))
        json.optJSONObject("iconPictures")?.let { pictures ->
            pictures.keys().forEach { name -> CustomIcons.restore(appContext, name, pictures.optString(name)) }
        }
        update { settings ->
            val (importedHidden, importedSearchable) = importHidden(json, settings)
            val dockColumns = json.optInt("dockColumns", settings.dockColumns)
                .coerceIn(MIN_DOCK_COLUMNS, MAX_DOCK_COLUMNS)
            settings.copy(
                themeMode = json.readEnum("theme", settings.themeMode),
                colorSource = when {
                    json.has("colorSource") -> json.readEnum("colorSource", settings.colorSource)
                    // Files from before the palette choice carry only the old switch.
                    json.has("dynamicColor") -> if (json.optBoolean("dynamicColor")) ColorSource.WALLPAPER else ColorSource.UMBREON
                    else -> settings.colorSource
                },
                customColor = json.optInt("customColor", settings.customColor),
                iconShape = json.readEnum("iconShape", settings.iconShape),
                themedIcons = json.optBoolean("themedIcons", settings.themedIcons),
                iconSizeDp = json.optInt("iconSizeDp", settings.iconSizeDp).coerceIn(36, 76),
                drawerColumns = json.optInt("drawerColumns", settings.drawerColumns).coerceIn(3, 6),
                showDrawerLabels = json.optBoolean("showDrawerLabels", settings.showDrawerLabels),
                drawerScrimAlpha = json.optInt("drawerScrimAlpha", settings.drawerScrimAlpha).coerceIn(0, 100),
                openKeyboardInDrawer = json.optBoolean("openKeyboardInDrawer", settings.openKeyboardInDrawer),
                drawerLayout = json.readEnum("drawerLayout", settings.drawerLayout),
                showDrawerIndex = json.optBoolean("showDrawerIndex", settings.showDrawerIndex),
                // Files from before hiding had two levels carry only the old all-or-nothing switch.
                searchHiddenApps = if (json.has("searchableHidden")) json.optBoolean("searchHiddenApps", settings.searchHiddenApps)
                else if (json.has("hidden")) true else settings.searchHiddenApps,
                // A backup file can turn the lock on but never off: switching it off takes the
                // owner's fingerprint or PIN, and importing a file must not be a way around that.
                lockHiddenApps = settings.lockHiddenApps || json.optBoolean("lockHiddenApps", false),
                showPrivateSpace = json.optBoolean("showPrivateSpace", settings.showPrivateSpace),
                enterAction = json.readEnum("enterAction", settings.enterAction),
                trackUsage = json.optBoolean("trackUsage", settings.trackUsage),
                searchSystemSettings = json.optBoolean("searchSystemSettings", settings.searchSystemSettings),
                searchCalculator = json.optBoolean("searchCalculator", settings.searchCalculator),
                searchAppShortcuts = json.optBoolean("searchAppShortcuts", settings.searchAppShortcuts),
                searchDial = json.optBoolean("searchDial", settings.searchDial),
                // A restored file can switch contact search on, but the permission is checked again
                // before every query, so it does nothing until the person grants it here.
                searchContacts = json.optBoolean("searchContacts", settings.searchContacts),
                gestures = if (json.has("gestures")) GestureBinding.decode(json.optString("gestures")) else settings.gestures,
                iconPack = if (json.has("iconPack")) json.optString("iconPack").takeIf { it.isNotBlank() } else settings.iconPack,
                iconOverrides = json.optJSONObject("iconOverrides")?.toStringMap() ?: settings.iconOverrides,
                labelOverrides = json.optJSONObject("labelOverrides")?.toStringMap() ?: settings.labelOverrides,
                badges = json.optBoolean("badges", settings.badges),
                badgeStyle = json.readEnum("badgeStyle", settings.badgeStyle),
                folders = json.optJSONObject("folders")?.let { Folder.decode(it.toString()) } ?: settings.folders,
                folderShape = json.readEnum("folderShape", settings.folderShape),
                sortFolders = json.optBoolean("sortFolders", settings.sortFolders),
                lockLayout = json.optBoolean("lockLayout", settings.lockLayout),
                homeSearchBar = json.optBoolean("homeSearchBar", settings.homeSearchBar),
                searchBarPosition = json.readEnum("searchBarPosition", settings.searchBarPosition),
                dockBackgroundAlpha = json.optInt("dockBackgroundAlpha", settings.dockBackgroundAlpha).coerceIn(0, 100),
                markNewApps = json.optBoolean("markNewApps", settings.markNewApps),
                appTransition = json.readEnum("appTransition", settings.appTransition),
                showDock = json.optBoolean("showDock", settings.showDock),
                dockColumns = dockColumns,
                showDockLabels = json.optBoolean("showDockLabels", settings.showDockLabels),
                homeColumns = json.optInt("homeColumns", settings.homeColumns).coerceIn(HomeLayout.MIN_COLUMNS, HomeLayout.MAX_COLUMNS),
                homeRows = json.optInt("homeRows", settings.homeRows).coerceIn(HomeLayout.MIN_ROWS, HomeLayout.MAX_ROWS),
                showHomeLabels = json.optBoolean("showHomeLabels", settings.showHomeLabels),
                showClock = json.optBoolean("showClock", settings.showClock),
                showDate = json.optBoolean("showDate", settings.showDate),
                clockFormat = json.readEnum("clockFormat", settings.clockFormat),
                // A present but empty array is a real value: a backup taken with nothing pinned
                // has to be able to clear the favorites it is restored over. Trimmed to the
                // imported dock size for the same reason as setDockColumns -- neither a backup
                // nor a hand-edited file may restore more pins than the dock will show.
                favorites = (json.optJSONArray("favorites")?.toStringList() ?: settings.favorites)
                    .take(dockColumns),
                hidden = importedHidden,
                searchableHidden = importedSearchable,
                homeApps = json.optJSONArray("homeApps")?.toStringList()?.mapNotNull { HomeApp.deserialize(it) } ?: settings.homeApps,
            )
        }
        true
    }.getOrDefault(false)

    internal companion object {
        /**
         * The hidden apps, and which of them search may find, that importing [json] over
         * [settings] leaves. Files from before hiding had two levels carry one switch for all
         * hidden apps instead of a per-app set. While hidden apps are locked, an import may hide
         * more but never reveal any: an app hidden from search stays hidden from search.
         */
        fun importHidden(json: JSONObject, settings: UmbreonSettings): Pair<Set<String>, Set<String>> {
            val fileHidden = json.optJSONArray("hidden")?.toStringList()?.toSet()
            val fileSearchable = json.optJSONArray("searchableHidden")?.toStringList()?.toSet()
                ?: fileHidden?.let { if (json.optBoolean("searchHiddenApps", false)) it else emptySet() }
            val hidden = (fileHidden ?: settings.hidden).let { if (settings.lockHiddenApps) it + settings.hidden else it }
            val searchable = (fileSearchable ?: settings.searchableHidden).let {
                if (settings.lockHiddenApps) it - settings.hiddenFromSearch else it
            }
            return hidden to (searchable intersect hidden)
        }

        /**
         * Version 1: the original export. Version 2 adds drawer, search, gesture, icon, badge and
         * folder settings under new keys, so a version-1 file simply leaves those at their current
         * values. A file from a newer Umbreon is read for the keys this version knows.
         */
        const val EXPORT_VERSION = 2

        /** Brings an older export up to the current shape. Rejects files that are not exports. */
        fun migrate(json: JSONObject): JSONObject {
            val format = json.optString("format", "")
            require(format.isEmpty() || format == "umbreon-settings") { "Not an Umbreon settings file" }
            require(json.has("version")) { "Not an Umbreon settings file" }
            // v1 -> v2: no renamed keys, only additions, so nothing to rewrite yet.
            return json
        }

        const val MIN_DOCK_COLUMNS = 3
        const val MAX_DOCK_COLUMNS = 6
        const val FILE_NAME = "umbreon_settings"
        const val DEVICE_FILE_NAME = "umbreon_device"
        const val KEY_THEME = "theme_mode"
        /** Read once, to migrate; [KEY_COLOR_SOURCE] replaced it. */
        const val KEY_DYNAMIC_COLOR = "dynamic_color"
        const val KEY_COLOR_SOURCE = "color_source"
        const val KEY_CUSTOM_COLOR = "custom_color"
        const val KEY_ICON_SHAPE = "icon_shape"
        const val KEY_THEMED_ICONS = "themed_icons"
        const val KEY_ICON_SIZE = "icon_size_dp"
        const val KEY_DRAWER_COLUMNS = "drawer_columns"
        const val KEY_DRAWER_LABELS = "drawer_labels"
        const val KEY_SCRIM = "drawer_scrim"
        const val KEY_DRAWER_KEYBOARD = "drawer_keyboard"
        const val KEY_DRAWER_LAYOUT = "drawer_layout"
        const val KEY_DRAWER_INDEX = "drawer_index"
        const val KEY_SEARCH_HIDDEN = "search_hidden"
        const val KEY_LOCK_HIDDEN = "lock_hidden"
        const val KEY_SHOW_PRIVATE_SPACE = "show_private_space"
        const val KEY_ENTER_ACTION = "enter_action"
        const val KEY_TRACK_USAGE = "track_usage"
        const val KEY_SEARCH_SETTINGS = "search_settings"
        const val KEY_SEARCH_CALCULATOR = "search_calculator"
        const val KEY_SEARCH_APP_SHORTCUTS = "search_app_shortcuts"
        const val KEY_SEARCH_DIAL = "search_dial"
        const val KEY_SEARCH_CONTACTS = "search_contacts"
        const val KEY_GESTURES = "gestures"
        const val KEY_ICON_PACK = "icon_pack"
        const val KEY_BADGES = "badges"
        const val KEY_FOLDERS = "folders"
        const val KEY_FOLDER_SHAPE = "folder_shape"
        const val KEY_SORT_FOLDERS = "sort_folders"
        const val KEY_LOCK_LAYOUT = "lock_layout"
        const val KEY_HOME_SEARCH = "home_search"
        const val KEY_DOCK_ALPHA = "dock_alpha"
        const val KEY_MARK_NEW = "mark_new"
        const val KEY_SHOW_HOME_LABELS = "home_labels"
        const val KEY_HOME_APPS = "home_apps"
        const val KEY_HOME_ROWS = "home_rows"
        const val KEY_HOME_COLUMNS = "home_columns"
        const val KEY_APP_TRANSITION = "app_transition"
        const val KEY_SEARCH_BAR_POSITION = "search_bar_position"
        const val KEY_PINNED_SHORTCUTS = "pinned_shortcuts"
        const val KEY_BADGE_STYLE = "badge_style"
        const val KEY_ICON_OVERRIDES = "icon_overrides"
        const val KEY_LABEL_OVERRIDES = "label_overrides"
        const val KEY_SHOW_DOCK = "show_dock"
        const val KEY_DOCK_COLUMNS = "dock_columns"
        const val KEY_DOCK_LABELS = "dock_labels"
        const val KEY_SHOW_CLOCK = "show_clock"
        const val KEY_SHOW_DATE = "show_date"
        const val KEY_CLOCK_FORMAT = "clock_format"
        const val KEY_FAVORITES = "favorites"
        const val KEY_HIDDEN = "hidden"
        const val KEY_SEARCHABLE_HIDDEN = "searchable_hidden"
        const val KEY_WIDGETS = "widgets"
        const val KEY_PENDING_WIDGET = "pending_widget"
        const val KEY_PENDING_PIN_WIDGET = "pending_pin_widget_id"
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

private fun JSONObject.toStringMap(): Map<String, String> =
    keys().asSequence().mapNotNull { key -> optString(key, "").takeIf { it.isNotBlank() }?.let { key to it } }.toMap()

/** One `key<TAB>value` pair per line. Keys and values never contain tabs or newlines. */
internal fun encodeMap(map: Map<String, String>): String =
    map.entries.joinToString("\n") { (key, value) -> "$key\t${value.replace('\n', ' ').replace('\t', ' ')}" }

internal fun decodeMap(text: String?): Map<String, String> {
    if (text.isNullOrEmpty()) return emptyMap()
    return text.split('\n').mapNotNull { line ->
        val parts = line.split('\t', limit = 2)
        if (parts.size == 2 && parts[0].isNotBlank() && parts[1].isNotBlank()) parts[0] to parts[1] else null
    }.toMap()
}
