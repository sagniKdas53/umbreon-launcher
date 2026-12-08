package io.github.sagnikdas53.umbreon

import androidx.compose.ui.geometry.Offset
import io.github.sagnikdas53.umbreon.data.GestureAction
import io.github.sagnikdas53.umbreon.data.GestureBinding
import io.github.sagnikdas53.umbreon.data.GestureType
import io.github.sagnikdas53.umbreon.ui.classify
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GesturesTest {

    private val t = 100f

    @Test
    fun `one finger vertical swipes`() {
        assertEquals(GestureType.SWIPE_UP, classify(1, Offset(0f, -200f), 0f, t))
        assertEquals(GestureType.SWIPE_DOWN, classify(1, Offset(10f, 200f), 0f, t))
        assertNull(classify(1, Offset(0f, 50f), 0f, t))
    }

    @Test
    fun `one finger horizontal swipes`() {
        assertEquals(GestureType.SWIPE_RIGHT, classify(1, Offset(300f, 150f), 0f, t))
        assertEquals(GestureType.SWIPE_LEFT, classify(1, Offset(-250f, 40f), 0f, t))
        // Short, or more vertical than horizontal, is not a sideways swipe.
        assertNull(classify(1, Offset(60f, 10f), 0f, t))
        assertEquals(GestureType.SWIPE_UP, classify(1, Offset(150f, -300f), 0f, t))
        // Two fingers sideways stays unassigned.
        assertNull(classify(2, Offset(300f, 0f), 0f, t))
    }

    @Test
    fun `two finger swipes and pinches`() {
        assertEquals(GestureType.TWO_FINGER_DOWN, classify(2, Offset(0f, 250f), 20f, t))
        assertEquals(GestureType.TWO_FINGER_UP, classify(2, Offset(0f, -250f), 0f, t))
        assertEquals(GestureType.PINCH_IN, classify(2, Offset(0f, 10f), -180f, t))
        assertEquals(GestureType.PINCH_OUT, classify(2, Offset(0f, 10f), 180f, t))
        assertNull(classify(2, Offset(0f, 10f), 20f, t))
    }

    @Test
    fun `bindings round trip and reject junk`() {
        val bindings = mapOf(
            GestureType.DOUBLE_TAP to GestureBinding(GestureAction.LOCK_SCREEN),
            GestureType.PINCH_IN to GestureBinding(GestureAction.LAUNCH_APP, "com.a/com.a.Main/0"),
        )
        assertEquals(bindings, GestureBinding.decode(GestureBinding.encode(bindings)))
        assertEquals(GestureBinding.DEFAULTS, GestureBinding.decode(null))
        assertEquals(emptyMap<GestureType, GestureBinding>(), GestureBinding.decode("NOPE=LOCK_SCREEN\nDOUBLE_TAP=BOGUS\nPINCH_IN=LAUNCH_APP"))
    }
}
