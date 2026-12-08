package io.github.sagnikdas53.umbreon

import io.github.sagnikdas53.umbreon.data.UsageStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UsageStoreTest {

    @Test
    fun topOrdersByScoreAndCapsAtLimit() {
        val scores = mapOf("a" to 1.0, "b" to 5.0, "c" to 3.0, "d" to 0.01)
        val top = UsageStore.top(listOf("a", "b", "c", "d", "e"), scores, limit = 2) { it }
        assertEquals(listOf("b", "c"), top)
    }

    @Test
    fun topIsEmptyWithoutCounts() {
        assertTrue(UsageStore.top(listOf("a"), emptyMap(), limit = 4) { it }.isEmpty())
    }

    @Test
    fun scoresHalveAfterTwoWeeks() {
        val twoWeeks = 14L * 86_400_000L
        assertEquals(4.0, UsageStore.decayed(8.0 to 0L, twoWeeks), 1e-9)
    }

    @Test
    fun malformedEntriesAreIgnored() {
        assertNull(UsageStore.parse("garbage"))
        assertEquals(2.5 to 10L, UsageStore.parse("2.5:10"))
    }
}
