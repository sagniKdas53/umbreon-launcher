package io.github.sagnikdas53.umbreon

import io.github.sagnikdas53.umbreon.data.PinnedShortcut
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PinnedShortcutTest {

    @Test
    fun `pins round trip, including ids with separators`() {
        val pin = PinnedShortcut("com.android.chrome", "https://x/y|z", 10)
        assertEquals(pin, PinnedShortcut.deserialize(pin.serialize()))
    }

    @Test
    fun `malformed pins are rejected`() {
        assertNull(PinnedShortcut.deserialize("com.a|notanumber|id"))
        assertNull(PinnedShortcut.deserialize("com.a|0|"))
        assertNull(PinnedShortcut.deserialize("garbage"))
    }
}
