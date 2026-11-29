package io.github.sagnikdas53.umbreon

import io.github.sagnikdas53.umbreon.data.AppSearch
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class AppSearchTest {

    private val defaultLocale: Locale = Locale.getDefault()

    @After
    fun restoreLocale() {
        Locale.setDefault(defaultLocale)
    }

    private val apps = listOf(
        "Calendar",
        "Calculator",
        "Camera",
        "Google Maps",
        "Gmail",
        "Signal",
        "Settings",
        "Pokédex",
        "F-Droid",
    )

    private fun search(query: String): List<String> =
        AppSearch.rank(apps, query, { it })

    @Test
    fun `exact title wins`() {
        assertEquals("Camera", search("camera").first())
    }

    @Test
    fun `prefix beats substring`() {
        val results = search("cal")
        assertTrue(results.take(2).containsAll(listOf("Calendar", "Calculator")))
    }

    @Test
    fun `initials match multi word names`() {
        val results = search("gm")
        // Gmail is a literal prefix so it leads, but Google Maps is still reachable by initials.
        assertEquals("Gmail", results.first())
        assertTrue("Google Maps" in results)
    }

    @Test
    fun `accents are ignored`() {
        assertEquals("Pokédex", search("pokedex").first())
    }

    @Test
    fun `separators are word boundaries`() {
        assertEquals("F-Droid", search("droid").first())
    }

    @Test
    fun `blank query keeps the original order`() {
        assertEquals(apps, search("   "))
        assertEquals(apps, search(""))
    }

    @Test
    fun `nonsense matches nothing`() {
        assertTrue(search("zzzqq").isEmpty())
    }

    @Test
    fun `subsequence still matches skipped letters`() {
        assertTrue(search("clndr").contains("Calendar"))
    }

    @Test
    fun `package name is searchable as a last resort`() {
        val ranked = AppSearch.rank(
            listOf("Phone" to "com.android.dialer"),
            "dialer",
            { it.first },
            { it.second },
        )
        assertEquals("Phone", ranked.single().first)
    }

    @Test
    fun `case folding does not follow the display locale`() {
        // Turkish lower-cases "I" to a dotless "i", which would stop a typed "i" from matching.
        Locale.setDefault(Locale.forLanguageTag("tr-TR"))
        assertEquals("instagram", AppSearch.normalize("Instagram"))
        assertEquals("Instagram", AppSearch.rank(listOf("Instagram", "Signal"), "insta", { it }).first())
    }

    @Test
    fun `shorter labels break ties`() {
        val ranked = AppSearch.rank(listOf("Settings", "Set"), "set", { it })
        assertEquals("Set", ranked.first())
    }

    @Test
    fun `prepared keys rank exactly like raw labels`() {
        val labels = listOf("Google Maps", "Gmail", "Calendar", "Contacts List", "Pokédex", "Set", "Settings")
        for (query in listOf("gm", "cal", "pokedex", "set", "ma", "clndr", "")) {
            assertEquals(
                AppSearch.rank(labels, query, { it }),
                AppSearch.rankPrepared(labels, query) { AppSearch.Prepared(it) },
            )
        }
    }
}
