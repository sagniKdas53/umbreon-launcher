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
 * Recognises one-finger swipes in any direction, two-finger vertical swipes and pinches on the home screen, deciding once
 * every finger has lifted.
 *
 * The tap detector on the same node sees each event first and consumes the down and up of every
 * gesture, so a consumed up or down says nothing. Only consumed movement means a child (a
 * scrolling widget) is handling the gesture, and then it is ignored. Once the fingers move past
 * the touch slop, this detector consumes the movement itself, which makes the tap detector cancel
 * its tap and long press instead of firing one at the end of a slow swipe.
 */
internal suspend fun PointerInputScope.detectHomeSwipes(
    threshold: Float,
    onGesture: (GestureType) -> Unit,
) {
    val slop = viewConfiguration.touchSlop
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        val origin = down.position
        var maxPointers = 1
        // A one-finger swipe is measured from where the finger went down, so a fast flick with a
        // single move event still counts its full travel.
        var start: Offset? = origin
        var last: Offset? = origin
        var startSpan = 0f
        var lastSpan = 0f
        var dragging = false
        var consumedByChild = false

        while (true) {
            val event = awaitPointerEvent()
            val moves = event.changes.filter { it.pressed && it.previousPressed }
            if (moves.any { it.isConsumed }) consumedByChild = true
            val pressed = event.changes.filter { it.pressed }

            if (pressed.size > maxPointers) {
                // A finger joined: measure the multi-finger gesture from here on.
                maxPointers = pressed.size
                start = null
            }
            // Fingers lifting in this event still count, so the release position is measured.
            val tracked = event.changes.filter { it.pressed || it.previousPressed }
            if (tracked.size == maxPointers) {
                val centroid = centroid(tracked)
                val span = span(tracked, centroid)
                if (start == null) {
                    start = centroid
                    startSpan = span
                }
                last = centroid
                lastSpan = span
            }
            if (!consumedByChild) {
                if (!dragging && pressed.any { (it.position - origin).getDistance() > slop }) dragging = true
                if (dragging) moves.forEach { it.consume() }
            }
            if (pressed.isEmpty()) break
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
    val dx = delta.x
    if (abs(dx) > threshold && abs(dx) > abs(dy)) return if (dx < 0) GestureType.SWIPE_LEFT else GestureType.SWIPE_RIGHT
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
