package io.github.sagnikdas53.umbreon.ui

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerInputScope
import io.github.sagnikdas53.umbreon.data.GestureType
import kotlin.math.abs
import kotlin.math.hypot

/**
 * Recognises one- and two-finger vertical swipes and pinches on the home screen, deciding once
 * every finger has lifted. Nothing is consumed, so taps and long presses still reach the tap
 * detector, and a gesture that a child (a scrolling widget) already consumed is ignored.
 */
internal suspend fun PointerInputScope.detectHomeSwipes(
    threshold: Float,
    onGesture: (GestureType) -> Unit,
) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false)
        var maxPointers = 1
        var start: Offset? = null
        var last: Offset? = null
        var startSpan = 0f
        var lastSpan = 0f
        var consumedByChild = false

        while (true) {
            val event = awaitPointerEvent()
            if (event.changes.any { it.isConsumed }) consumedByChild = true
            val pressed = event.changes.filter { it.pressed }
            if (pressed.isEmpty()) break

            if (pressed.size > maxPointers) {
                // A finger joined: measure the multi-finger gesture from here on.
                maxPointers = pressed.size
                start = null
            }
            if (pressed.size == maxPointers) {
                val centroid = centroid(pressed)
                val span = span(pressed, centroid)
                if (start == null) {
                    start = centroid
                    startSpan = span
                }
                last = centroid
                lastSpan = span
            }
        }

        if (consumedByChild) return@awaitEachGesture
        val from = start ?: return@awaitEachGesture
        val to = last ?: return@awaitEachGesture
        classify(maxPointers, to - from, lastSpan - startSpan, threshold)?.let(onGesture)
    }
}

/** Pure decision, so it can be unit tested. */
internal fun classify(pointers: Int, delta: Offset, spanChange: Float, threshold: Float): GestureType? {
    val dy = delta.y
    val vertical = abs(dy) > threshold && abs(dy) > abs(delta.x)
    if (pointers >= 2) {
        if (abs(spanChange) > threshold && abs(spanChange) > abs(dy)) {
            return if (spanChange < 0) GestureType.PINCH_IN else GestureType.PINCH_OUT
        }
        if (vertical) return if (dy < 0) GestureType.TWO_FINGER_UP else GestureType.TWO_FINGER_DOWN
        return null
    }
    if (vertical) return if (dy < 0) GestureType.SWIPE_UP else GestureType.SWIPE_DOWN
    return null
}

private fun centroid(changes: List<PointerInputChange>): Offset {
    var x = 0f
    var y = 0f
    for (change in changes) {
        x += change.position.x
        y += change.position.y
    }
    return Offset(x / changes.size, y / changes.size)
}

private fun span(changes: List<PointerInputChange>, centroid: Offset): Float {
    if (changes.size < 2) return 0f
    var total = 0f
    for (change in changes) {
        total += hypot(change.position.x - centroid.x, change.position.y - centroid.y)
    }
    return total / changes.size
}
