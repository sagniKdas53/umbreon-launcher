package io.github.sagnikdas53.umbreon.ui

import android.app.Application
import java.text.Collator
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.sagnikdas53.umbreon.UmbreonApp
import io.github.sagnikdas53.umbreon.data.AppEntry
import io.github.sagnikdas53.umbreon.data.AppKey
import io.github.sagnikdas53.umbreon.data.AppSearch
import io.github.sagnikdas53.umbreon.data.HideLevel
import io.github.sagnikdas53.umbreon.data.LiveShortcut
import io.github.sagnikdas53.umbreon.data.PinnedShortcut
import io.github.sagnikdas53.umbreon.data.PinnedShortcuts
import io.github.sagnikdas53.umbreon.data.PrivateSpace
import io.github.sagnikdas53.umbreon.data.DockItem
import io.github.sagnikdas53.umbreon.data.CustomIcons
import kotlinx.coroutines.launch
import io.github.sagnikdas53.umbreon.data.Folder
import io.github.sagnikdas53.umbreon.data.SeenStore
import io.github.sagnikdas53.umbreon.system.Badges
import io.github.sagnikdas53.umbreon.data.Calculator
import io.github.sagnikdas53.umbreon.data.ContactsSearch
import io.github.sagnikdas53.umbreon.data.SearchExtras
import io.github.sagnikdas53.umbreon.data.SystemSettingsSearch
import io.github.sagnikdas53.umbreon.data.AppShortcut
import io.github.sagnikdas53.umbreon.data.AppShortcutSearch
import io.github.sagnikdas53.umbreon.data.PhoneNumbers
import io.github.sagnikdas53.umbreon.data.UsageStore
import io.github.sagnikdas53.umbreon.data.SettingsRepository
import io.github.sagnikdas53.umbreon.data.UmbreonSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn

/**
 * Derives everything the UI shows from the two sources of truth -- the installed apps and the
 * user's settings -- so no screen has to filter or sort anything itself.
 */
class LauncherViewModel(application: Application) : AndroidViewModel(application) {

    private val umbreon = application as UmbreonApp

    val settingsRepository: SettingsRepository = umbreon.settings
    val settings: StateFlow<UmbreonSettings> = umbreon.settings.state
    /** Installed apps with the person's renames and icon choices applied. */
    val allApps: StateFlow<List<AppEntry>> =
        combine(
            umbreon.apps.apps,
            umbreon.settings.state.map { it.labelOverrides to it.iconOverrides }.distinctUntilChanged(),
        ) { apps, (labels, icons) -> decorate(apps, labels, icons) }
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.Eagerly, umbreon.apps.apps.value)
    val loading: StateFlow<Boolean> = umbreon.apps.loading

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    /**
     * Everything the drawer's main grid may show: installed apps minus the ones the user hid and
     * the ones in Private Space, which get a container of their own.
     */
    val drawerApps: StateFlow<List<AppEntry>> =
        combine(allApps, settings) { apps, settings ->
            apps.filterNot { it.isPrivate || settings.isHidden(it.key) }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Android 15's Private Space, or null where there is none (or it cannot be seen). */
    val privateSpace: StateFlow<PrivateSpace?> = umbreon.apps.privateSpace

    /** Apps in Private Space; always empty while it is locked, since nothing is listed then. */
    val privateApps: StateFlow<List<AppEntry>> =
        combine(allApps, settings) { apps, settings ->
            apps.filter { it.isPrivate && !settings.isHidden(it.key) }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun setPrivateSpaceLocked(locked: Boolean) = umbreon.apps.setPrivateSpaceLocked(locked)

    /**
     * What a typed search looks through: every app, less hidden ones, except those hidden from the
     * drawer only while hidden apps are allowed in search. Apps hidden from search too never show,
     * and search never hints that they exist. Private Space apps are included while it is unlocked
     * and absent from [allApps] while it is locked.
     */
    private val searchPool: Flow<List<AppEntry>> =
        combine(allApps, settings) { all, settings ->
            if (settings.hidden.isEmpty()) all else all.filter { settings.searchable(it.key) }
        }

    val searchResults: StateFlow<List<AppEntry>> =
        combine(searchPool, drawerApps, _query) { pool, drawer, query ->
            // Hidden apps stay out of the drawer; only those hidden from the drawer alone are searchable.
            if (query.isBlank()) drawer else AppSearch.rankPrepared(pool, query) { it.searchKey }
        }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /**
     * Calculator, settings pages and contacts for the current query. Debounced so the contacts
     * provider is not queried on every keystroke, and run off the main thread.
     */
    @OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
    val searchExtras: StateFlow<SearchExtras> =
        combine(_query, settings) { query, settings -> query to settings }
            .debounce { (query, _) -> if (query.isBlank()) 0L else 120L }
            .mapLatest { (query, settings) ->
                if (query.isBlank()) return@mapLatest SearchExtras.NONE
                val normalized = AppSearch.normalize(query)
                SearchExtras(
                    calculation = if (settings.searchCalculator) Calculator.evaluate(query) else null,
                    dial = if (settings.searchDial) PhoneNumbers.parse(query) else null,
                    settings = if (settings.searchSystemSettings) SystemSettingsSearch.search(normalized) else emptyList(),
                    contacts = if (settings.searchContacts) ContactsSearch.search(application, query) else emptyList(),
                    query = query,
                )
            }
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SearchExtras.NONE)

    /** Most used apps for the top of the drawer, empty unless usage tracking is on. */
    val frequentApps: StateFlow<List<AppEntry>> =
        combine(drawerApps, settings, umbreon.usage.scores) { apps, settings, scores ->
            if (!settings.trackUsage) emptyList()
            else UsageStore.top(apps, scores, settings.drawerColumns) { it.key.serialize() }
        }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Badge counts, or nothing at all while badges are switched off. */
    val badges: StateFlow<BadgeDisplay> =
        combine(Badges.state, settings) { state, settings ->
            if (!settings.badges) BadgeDisplay() else BadgeDisplay(state.mapValues { it.value.count }, settings.badgeStyle)
        }.distinctUntilChanged().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), BadgeDisplay())

    fun recordLaunch(entry: AppEntry) {
        // Nothing about Private Space apps is written down, not even a launch count.
        if (entry.isPrivate) return
        if (settings.value.trackUsage) umbreon.usage.recordLaunch(entry.key)
        if (entry.key.serialize() in newApps.value) umbreon.seen.markOpened(entry.key)
    }

    fun clearUsage() = umbreon.usage.clear()

    /** Dock contents, in the order the user pinned them, skipping apps that are gone. */
    val dock: StateFlow<List<DockItem>> =
        combine(allApps, settings) { apps, settings -> buildDock(apps, settings) }
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** The installed apps that are on a home page, by serialized key. */
    val homeEntries: StateFlow<Map<String, AppEntry>> =
        combine(allApps, settings) { apps, settings ->
            if (settings.homeApps.isEmpty()) return@combine emptyMap()
            val wanted = settings.homeApps.mapTo(HashSet()) { it.key }
            apps.filter { it.key.serialize() in wanted }.associateBy { it.key.serialize() }
        }
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    /** Apps installed in the last few days and not opened since, marked in the drawer. */
    val newApps: StateFlow<Set<String>> =
        combine(allApps, settings, umbreon.seen.opened) { apps, settings, opened ->
            if (!settings.markNewApps) return@combine emptySet()
            val cutoff = System.currentTimeMillis() - SeenStore.NEW_FOR_MS
            apps.asSequence()
                .filter { runCatching { it.info.firstInstallTime }.getOrDefault(0L) > cutoff }
                .map { it.key.serialize() }
                .filterNot { it in opened }
                .toSet()
        }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    /**
     * Shortcuts other apps pinned to Umbreon, resolved again whenever pins change, an app reports
     * its shortcuts changed (renamed, disabled, re-enabled), or the app list reloads.
     */
    val shortcuts: StateFlow<List<LiveShortcut>> =
        combine(umbreon.apps.shortcutGeneration, settings.map { it.pinnedShortcuts }.distinctUntilChanged()) { _, pins ->
            PinnedShortcuts.load(umbreon, pins.mapNotNull(PinnedShortcut::deserialize))
        }.flowOn(Dispatchers.IO).combine(settings) { list, settings ->
            // With the lock on, a shortcut pinned from an app hidden from search is as hidden as
            // the app: it would otherwise be a way into it that skips the lock.
            if (!settings.lockHiddenApps || settings.hiddenFromSearch.isEmpty()) list
            else list.filterNot { isProtected(it, settings) }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /**
     * Whether [shortcut] belongs to a hidden app: its own activity when it names one, otherwise any
     * hidden activity of the same package in the same profile.
     */
    private fun isProtected(shortcut: LiveShortcut, settings: UmbreonSettings): Boolean {
        val pin = shortcut.pin
        val activity = shortcut.info.activity
        if (activity != null) {
            return settings.isHiddenFromSearch(AppKey(activity.packageName, activity.className, pin.userSerial))
        }
        val prefix = "${pin.packageName}/"
        val suffix = "/${pin.userSerial}"
        return settings.hiddenFromSearch.any { it.startsWith(prefix) && it.endsWith(suffix) }
    }

    /** Shortcuts matching the current query, shown with the search extras. */
    val shortcutResults: StateFlow<List<LiveShortcut>> =
        combine(shortcuts, _query) { list, query ->
            if (query.isBlank()) emptyList() else AppSearch.rankPrepared(list, query) { it.searchKey }.take(4)
        }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /**
     * Shortcuts of every app search may show, loaded only once a query is typed and dropped again
     * when the drawer goes away. Reloaded when an app changes its shortcuts or the list changes.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    private val appShortcuts: Flow<List<AppShortcut>> =
        combine(_query.map { it.isNotBlank() }.distinctUntilChanged(), settings.map { it.searchAppShortcuts }.distinctUntilChanged()) { typing, on ->
            typing && on
        }.distinctUntilChanged().flatMapLatest { active ->
            if (!active) flowOf(emptyList())
            else combine(umbreon.apps.shortcutGeneration, searchPool) { _, pool ->
                // Same pool as app results, so a hidden app's actions stay hidden with it.
                AppShortcutSearch.load(umbreon, pool)
            }.flowOn(Dispatchers.IO)
        }

    /** Actions inside apps matching the current query. */
    val appShortcutResults: StateFlow<List<AppShortcut>> =
        combine(appShortcuts, _query) { list, query -> AppShortcutSearch.search(list, query) }
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun removeShortcut(shortcut: LiveShortcut) {
        val id = shortcut.pin.serialize()
        val remaining = settings.value.pinnedShortcuts - id
        PinnedShortcuts.unpin(umbreon, shortcut.pin, remaining.mapNotNull(PinnedShortcut::deserialize))
        update { it.copy(pinnedShortcuts = it.pinnedShortcuts - id) }
    }

    fun addToFolder(entry: AppEntry, folderId: String?, name: String = "Folder") =
        settingsRepository.addToFolder(entry.key, folderId, name)

    fun removeFromFolder(entry: AppEntry) = settingsRepository.removeFromFolder(entry.key)
    fun renameFolder(id: String, name: String) = settingsRepository.renameFolder(id, name)
    fun deleteFolder(id: String) = settingsRepository.deleteFolder(id)

    val hiddenApps: StateFlow<List<AppEntry>> =
        combine(allApps, settings) { apps, settings ->
            apps.filter { settings.isHidden(it.key) }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun rename(entry: AppEntry, label: String?) = update { settings ->
        val id = entry.key.serialize()
        val clean = label?.trim()?.takeIf { it.isNotEmpty() && it != entry.originalLabel }
        settings.copy(labelOverrides = if (clean == null) settings.labelOverrides - id else settings.labelOverrides + (id to clean))
    }

    fun setIconOverride(entry: AppEntry, value: String?) = setIconOverride(entry.key.serialize(), value)

    /** Same as above, by an app's serialized key, for when only the key survived (say, the photo picker). */
    fun setIconOverride(id: String, value: String?) {
        update { settings ->
            settings.copy(iconOverrides = if (value == null) settings.iconOverrides - id else settings.iconOverrides + (id to value))
        }
        // Pictures that no app uses any more, including ones picked and then cancelled.
        viewModelScope.launch(Dispatchers.IO) { CustomIcons.prune(getApplication()) { settings.value.iconOverrides.values } }
    }

    fun setQuery(value: String) {
        _query.value = value
    }

    fun clearQuery() {
        _query.value = ""
    }

    fun toggleFavorite(entry: AppEntry) {
        settingsRepository.toggleFavorite(entry.key, settings.value.dockColumns)
    }

    /** Dock capacity, which also trims pins that no longer fit. */
    fun setDockColumns(count: Int) {
        settingsRepository.setDockColumns(count)
    }

    fun toggleHidden(entry: AppEntry) {
        settingsRepository.toggleHidden(entry.key)
    }

    fun setHidden(entry: AppEntry, level: HideLevel) {
        settingsRepository.setHidden(entry.key, level)
    }

    fun update(transform: (UmbreonSettings) -> UmbreonSettings) {
        settingsRepository.update(transform)
    }

    private companion object {
        fun buildDock(apps: List<AppEntry>, settings: UmbreonSettings): List<DockItem> {
            // With the lock on, apps hidden from search stay off the dock too, whatever a backup
            // pinned there: the dock is outside the lock, and its long-press menu offers Unhide.
            val byKey = apps.asSequence()
                .filterNot { settings.lockHiddenApps && settings.isHiddenFromSearch(it.key) }
                .associateBy { it.key.serialize() }
            return settings.favorites.mapNotNull { id ->
                val folderId = Folder.idOf(id)
                if (folderId == null) {
                    byKey[id]?.let { DockItem.App(it) }
                } else {
                    val folder = settings.folders[folderId] ?: return@mapNotNull null
                    var members = folder.apps.mapNotNull { byKey[it] }
                    if (settings.sortFolders) members = members.sortedBy { it.label.lowercase() }
                    DockItem.Group(folderId, folder.name, members)
                }
            }
        }

        fun decorate(apps: List<AppEntry>, labels: Map<String, String>, icons: Map<String, String>): List<AppEntry> {
            if (labels.isEmpty() && icons.isEmpty()) return apps
            val decorated = apps.map { entry ->
                val id = entry.key.serialize()
                entry.withOverrides(labels[id], icons[id])
            }
            if (labels.isEmpty()) return decorated
            // Renamed apps move to where their new name sorts.
            val collator = Collator.getInstance().apply { strength = Collator.SECONDARY }
            return decorated.sortedWith { a, b -> collator.compare(a.label, b.label) }
        }
    }
}
