package io.github.sagnikdas53.umbreon

import io.github.sagnikdas53.umbreon.data.AppSearch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppSearchTest {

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
    fun `shorter labels break ties`() {
        val ranked = AppSearch.rank(listOf("Settings", "Set"), "set", { it })
        assertEquals("Set", ranked.first())
    }
}
