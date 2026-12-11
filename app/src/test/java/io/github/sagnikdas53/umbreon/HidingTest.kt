package io.github.sagnikdas53.umbreon

import io.github.sagnikdas53.umbreon.data.AppKey
import io.github.sagnikdas53.umbreon.data.AppSearch
import io.github.sagnikdas53.umbreon.data.SettingsRepository
import io.github.sagnikdas53.umbreon.data.UmbreonSettings
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HidingTest {

    private val bank = AppKey("com.bank", "com.bank.Main", 0L)
    private val termux = AppKey("com.termux", "com.termux.app.TermuxActivity", 0L)
    private val maps = AppKey("com.maps", "com.maps.Main", 0L)

    private val settings = UmbreonSettings(
        hidden = setOf(bank.serialize(), termux.serialize()),
        searchableHidden = setOf(termux.serialize()),
    )

    @Test
    fun appsHiddenFromTheDrawerOnlyCanBeSearched() {
        assertTrue(settings.searchable(termux))
        assertTrue(settings.searchable(maps))
        assertFalse(settings.searchable(bank))
    }

    @Test
    fun theSearchSwitchKeepsEveryHiddenAppOutOfSearch() {
        val off = settings.copy(searchHiddenApps = false)
        assertFalse(off.searchable(termux))
        assertFalse(off.searchable(bank))
        assertTrue(off.searchable(maps))
    }

    @Test
    fun onlyAppsHiddenFromSearchAreProtected() {
        assertTrue(settings.isHiddenFromSearch(bank))
        assertFalse(settings.isHiddenFromSearch(termux))
        assertFalse(settings.isHiddenFromSearch(maps))
        assertEquals(setOf(bank.serialize()), settings.hiddenFromSearch)
    }

    @Test
    fun unhidingAnAppDropsItsSearchLevelToo() {
        val shown = settings.copy(hidden = settings.hidden - termux.serialize()).withConsistentFolders()
        assertEquals(emptySet<String>(), shown.searchableHidden)
    }

    @Test
    fun oldBackupsKeepTheirAllOrNothingSearchSwitch() {
        val hidden = JSONArray(listOf(bank.serialize(), termux.serialize()))
        val searched = SettingsRepository.importHidden(
            JSONObject().put("hidden", hidden).put("searchHiddenApps", true), UmbreonSettings(),
        )
        assertEquals(setOf(bank.serialize(), termux.serialize()), searched.second)
        val notSearched = SettingsRepository.importHidden(
            JSONObject().put("hidden", hidden).put("searchHiddenApps", false), UmbreonSettings(),
        )
        assertEquals(emptySet<String>(), notSearched.second)
    }

    @Test
    fun aLockedImportCannotMakeAnAppSearchable() {
        val locked = settings.copy(lockHiddenApps = true)
        val json = JSONObject()
            .put("hidden", JSONArray(listOf(termux.serialize())))
            .put("searchableHidden", JSONArray(listOf(bank.serialize(), termux.serialize())))
        val (hidden, searchable) = SettingsRepository.importHidden(json, locked)
        assertTrue(bank.serialize() in hidden)
        assertEquals(setOf(termux.serialize()), searchable)
    }

    @Test
    fun strongMatchesAreNameOrWordPrefixes() {
        val phone = AppSearch.Prepared("Phone")
        assertTrue(AppSearch.isStrongMatch(phone, "phon"))
        assertTrue(AppSearch.isStrongMatch(AppSearch.Prepared("Google Maps"), "maps"))
        assertFalse(AppSearch.isStrongMatch(phone, "p"))
        assertFalse(AppSearch.isStrongMatch(AppSearch.Prepared("Google Maps"), "gm"))
        assertFalse(AppSearch.isStrongMatch(phone, "hone"))
        assertFalse(AppSearch.isStrongMatch(null, "phone"))
    }
}
