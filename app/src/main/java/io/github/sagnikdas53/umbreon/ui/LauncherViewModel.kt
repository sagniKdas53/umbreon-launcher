package io.github.sagnikdas53.umbreon.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.sagnikdas53.umbreon.UmbreonApp
import io.github.sagnikdas53.umbreon.data.AppEntry
import io.github.sagnikdas53.umbreon.data.AppSearch
import io.github.sagnikdas53.umbreon.data.Calculator
import io.github.sagnikdas53.umbreon.data.ContactsSearch
import io.github.sagnikdas53.umbreon.data.SearchExtras
import io.github.sagnikdas53.umbreon.data.SystemSettingsSearch
import io.github.sagnikdas53.umbreon.data.UsageStore
import io.github.sagnikdas53.umbreon.data.SettingsRepository
import io.github.sagnikdas53.umbreon.data.UmbreonSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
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
    val allApps: StateFlow<List<AppEntry>> = umbreon.apps.apps
    val loading: StateFlow<Boolean> = umbreon.apps.loading

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    /** Everything the drawer may show: installed apps minus the ones the user hid. */
    val drawerApps: StateFlow<List<AppEntry>> =
        combine(allApps, settings) { apps, settings ->
            if (settings.hidden.isEmpty()) apps else apps.filterNot { settings.isHidden(it.key) }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val searchResults: StateFlow<List<AppEntry>> =
        combine(allApps, drawerApps, settings, _query) { all, drawer, settings, query ->
            // Hidden apps stay out of the drawer, and out of search unless the person asked.
            val pool = if (query.isNotBlank() && settings.searchHiddenApps) all else drawer
            AppSearch.rankPrepared(pool, query) { it.searchKey }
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

    fun recordLaunch(entry: AppEntry) {
        if (settings.value.trackUsage) umbreon.usage.recordLaunch(entry.key)
    }

    fun clearUsage() = umbreon.usage.clear()

    /** Dock contents, in the order the user pinned them, skipping apps that are gone. */
    val favorites: StateFlow<List<AppEntry>> =
        combine(allApps, settings) { apps, settings ->
            val byKey = apps.associateBy { it.key }
            settings.favoriteKeys.mapNotNull { byKey[it] }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val hiddenApps: StateFlow<List<AppEntry>> =
        combine(allApps, settings) { apps, settings ->
            apps.filter { settings.isHidden(it.key) }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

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

    fun update(transform: (UmbreonSettings) -> UmbreonSettings) {
        settingsRepository.update(transform)
    }
}
