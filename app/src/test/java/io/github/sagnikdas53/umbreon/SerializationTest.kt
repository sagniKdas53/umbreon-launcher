package io.github.sagnikdas53.umbreon

import io.github.sagnikdas53.umbreon.data.AppKey
import io.github.sagnikdas53.umbreon.data.WidgetEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SerializationTest {

    @Test
    fun `app keys survive a round trip`() {
        val key = AppKey("com.example.app", "com.example.app.MainActivity", 11L)
        assertEquals(key, AppKey.deserialize(key.serialize()))
    }

    @Test
    fun `malformed app keys are rejected rather than guessed at`() {
        assertNull(AppKey.deserialize("com.example.app"))
        assertNull(AppKey.deserialize("com.example.app/Main/notanumber"))
        assertNull(AppKey.deserialize(""))
    }

    @Test
    fun `widget entries survive a round trip`() {
        val widget = WidgetEntry(42, 180)
        assertEquals(widget, WidgetEntry.deserialize(widget.serialize()))
    }

    @Test
    fun `widget heights are clamped when read back`() {
        assertEquals(WidgetEntry.MAX_HEIGHT_DP, WidgetEntry.deserialize("7:9000")?.heightDp)
        assertEquals(WidgetEntry.MIN_HEIGHT_DP, WidgetEntry.deserialize("7:1")?.heightDp)
    }

    @Test
    fun `malformed widget entries are rejected`() {
        assertNull(WidgetEntry.deserialize("nope"))
        assertNull(WidgetEntry.deserialize("1:2:3"))
    }
}
