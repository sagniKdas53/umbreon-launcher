package io.github.sagnikdas53.umbreon

import io.github.sagnikdas53.umbreon.data.AppKey
import io.github.sagnikdas53.umbreon.data.AppSearch
import io.github.sagnikdas53.umbreon.data.AppShortcutSearch
import io.github.sagnikdas53.umbreon.data.PhoneNumbers
import io.github.sagnikdas53.umbreon.data.Calculator
import io.github.sagnikdas53.umbreon.data.ContactsSearch
import io.github.sagnikdas53.umbreon.data.ContactsSearch.PhoneNumber
import io.github.sagnikdas53.umbreon.data.SystemSettingsSearch
import io.github.sagnikdas53.umbreon.data.UsageStore
import io.github.sagnikdas53.umbreon.ui.DrawerIndex
import io.github.sagnikdas53.umbreon.ui.isPrivateSpaceQuery
import org.junit.Assert.assertFalse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchExtrasTest {

    @Test
    fun `calculator handles precedence, powers and parentheses`() {
        assertEquals("14", Calculator.evaluate("2+3*4"))
        assertEquals("20", Calculator.evaluate("(2+3)*4"))
        assertEquals("1024", Calculator.evaluate("2^10"))
        assertEquals("0.5", Calculator.evaluate("1/2"))
        assertEquals("1", Calculator.evaluate("7 % 3"))
        assertEquals("42", Calculator.evaluate("6x7"))
        assertEquals("-1", Calculator.evaluate("-3+2"))
    }

    @Test
    fun `calculator applies powers before a leading minus`() {
        assertEquals("-4", Calculator.evaluate("-2^2"))
        assertEquals("4", Calculator.evaluate("(-2)^2"))
        assertEquals("0.25", Calculator.evaluate("2^-2"))
        assertEquals("-8", Calculator.evaluate("2*-2^2"))
        assertEquals("512", Calculator.evaluate("2^3^2"))
    }

    @Test
    fun `calculator keeps huge results short`() {
        val big = Calculator.evaluate("(10^999)^999")!!
        assertTrue(big, big.length < 40)
        assertEquals("1E+998001", big)
        val nested = Calculator.evaluate("((10^999)^999)^999")
        assertTrue(nested == null || nested.length < 40)
        assertNull(Calculator.evaluate("2^4294967296"))
        assertNull(Calculator.evaluate("2^4294967297"))
        assertNull(Calculator.evaluate("2^((10^999)^999)"))
        assertNull(Calculator.evaluate("2^0.5"))
    }

    @Test
    fun `usage scores are all decayed to the same moment`() {
        val day = 86_400_000L
        val decayed = UsageStore.decayAll(mapOf("a" to (10.0 to 0L), "b" to (3.0 to 28 * day)), 28 * day)
        assertEquals(2.5, decayed.getValue("a"), 1e-9)
        assertEquals(3.0, decayed.getValue("b"), 1e-9)
    }

    @Test
    fun `calculator ignores things that are not sums`() {
        assertNull(Calculator.evaluate("maps"))
        assertNull(Calculator.evaluate("42"))
        assertNull(Calculator.evaluate("-5"))
        assertNull(Calculator.evaluate("1/0"))
        assertNull(Calculator.evaluate("2+"))
        assertNull(Calculator.evaluate("box"))
        assertNull(Calculator.evaluate("(1+2"))
    }

    @Test
    fun `settings search finds pages by title and synonym`() {
        assertEquals("Wi-Fi", SystemSettingsSearch.search(AppSearch.normalize("wifi")).first().title)
        assertEquals("Display", SystemSettingsSearch.search(AppSearch.normalize("bright")).first().title)
        assertTrue(SystemSettingsSearch.search(AppSearch.normalize("b")).isEmpty())
        assertTrue(SystemSettingsSearch.search(AppSearch.normalize("zzqx")).isEmpty())
        // Mid-word hits are not offered: "cal" is inside "locale" but should not find Language.
        assertTrue(SystemSettingsSearch.search(AppSearch.normalize("cal")).none { it.title == "Language" })
        assertEquals("Bluetooth", SystemSettingsSearch.search(AppSearch.normalize("blue")).first().title)
    }

    @Test
    fun `usage decays by half every two weeks`() {
        val day = 86_400_000L
        assertEquals(4.0, UsageStore.decayed(8.0 to 0L, 14 * day), 1e-9)
        assertEquals(0.0, UsageStore.decayed(null, 0L), 0.0)
        assertNull(UsageStore.parse("garbage"))
        assertEquals(3.0 to 5L, UsageStore.parse("3.0:5"))
    }

    @Test
    fun `top apps are ordered by score and capped`() {
        val keys = listOf("a", "b", "c", "d")
        val scores = mapOf("a" to 1.0, "c" to 5.0, "d" to 3.0)
        assertEquals(listOf("c", "d"), UsageStore.top(keys, scores, 2) { it })
        assertTrue(UsageStore.top(keys, emptyMap(), 4) { it }.isEmpty())
    }

    @Test
    fun `index groups by first letter with digits and symbols last`() {
        val index = DrawerIndex.fromLabels(listOf("1Password", "Ádobe", "Amazon", "Bank", "Zoom"))
        assertEquals(listOf('A', 'B', 'Z', '#'), index.letters)
        assertEquals(1, index.positions['A'])
        assertEquals(0, index.positions['#'])
    }

    @Test
    fun `app keys serialise stably`() {
        val key = AppKey("com.example", "com.example.Main", 0)
        assertEquals(key, AppKey.deserialize(key.serialize()))
    }

    @Test
    fun `phone numbers are recognised and sums are not`() {
        assertEquals("+1 (555) 123-4567", PhoneNumbers.parse(" +1 (555) 123-4567 "))
        assertEquals("112", PhoneNumbers.parse("112"))
        assertEquals("(555) 1234", PhoneNumbers.parse("(555) 1234"))
        assertEquals("*#06#", PhoneNumbers.parse("*#06#"))
        assertNull(PhoneNumbers.parse("12"))
        assertNull(PhoneNumbers.parse("2+3"))
        assertNull(PhoneNumbers.parse("6x7"))
        assertNull(PhoneNumbers.parse("12*34"))
        assertNull(PhoneNumbers.parse("1password"))
        assertNull(PhoneNumbers.parse("555) 123"))
        assertNull(PhoneNumbers.parse("hello"))
    }

    @Test
    fun `app actions match on whole words, not loose letters`() {
        val labels = listOf("New tab", "New incognito tab", "Compose", "Scan QR code", "Settings")
        val find = { q: String -> AppShortcutSearch.best(labels, q, 4) { AppSearch.Prepared(it) } }
        assertEquals(listOf("Compose"), find("comp"))
        assertEquals(listOf("New tab", "New incognito tab"), find("new"))
        assertEquals(listOf("Scan QR code"), find("qr"))
        assertEquals(listOf("New incognito tab"), find("incog"))
        // A substring or subsequence alone is not enough.
        assertEquals(emptyList<String>(), find("ompo"))
        assertEquals(emptyList<String>(), find("c"))
    }

    @Test
    fun `private space is found by name only`() {
        assertTrue(isPrivateSpaceQuery("private"))
        assertTrue(isPrivateSpaceQuery("Pri"))
        assertTrue(isPrivateSpaceQuery("space"))
        assertTrue(isPrivateSpaceQuery("private sp"))
        assertFalse(isPrivateSpaceQuery("pr"))
        assertFalse(isPrivateSpaceQuery("vate"))
        assertFalse(isPrivateSpaceQuery("photos"))
    }

    @Test
    fun `one tap calls the default number, or the only one`() {
        assertEquals("+91 1", ContactsSearch.pickNumber(listOf(PhoneNumber("+91 1", "+911", false))))
        assertEquals(
            "work",
            ContactsSearch.pickNumber(
                listOf(PhoneNumber("home", "+912", false), PhoneNumber("work", "+913", true)),
            ),
        )
        // The same number from two synced accounts is still one number.
        assertEquals(
            "98765 43210",
            ContactsSearch.pickNumber(
                listOf(PhoneNumber("98765 43210", "+919876543210", false), PhoneNumber("+919876543210", "+919876543210", false)),
            ),
        )
    }

    @Test
    fun `several numbers and no default leaves the choice to the contact card`() {
        assertNull(
            ContactsSearch.pickNumber(listOf(PhoneNumber("1", "+911", false), PhoneNumber("2", "+912", false))),
        )
        assertNull(ContactsSearch.pickNumber(emptyList()))
    }
}
