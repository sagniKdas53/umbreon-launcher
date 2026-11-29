package io.github.sagnikdas53.umbreon.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.sagnikdas53.umbreon.UmbreonApp
import io.github.sagnikdas53.umbreon.data.AppEntry
import io.github.sagnikdas53.umbreon.data.AppSearch
import io.github.sagnikdas53.umbreon.data.SettingsRepository
import io.github.sagnikdas53.umbreon.data.UmbreonSettings
import kotlinx.coroutines.Dispatchers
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
        combine(drawerApps, _query) { apps, query ->
            AppSearch.rankPrepared(apps, query) { it.searchKey }
        }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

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
