package io.github.sagnikdas53.umbreon.ui

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.composed
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import io.github.sagnikdas53.umbreon.data.AppEntry
import io.github.sagnikdas53.umbreon.data.WidgetEntry

/** Where a dragged app came from, which decides what dropping it elsewhere means. */
enum class DragSource { DRAWER, HOME, DOCK }

/** What is being dragged. */
sealed interface DragPayload {
    data class App(val entry: AppEntry, val source: DragSource) : DragPayload
    data class Widget(val widget: WidgetEntry) : DragPayload
}

/** The home grid's place on screen, refreshed by the grid whenever it is laid out. */
class GridGeometry(val bounds: Rect, val columns: Int, val rows: Int, val page: Int) {
    val cellWidth: Float get() = bounds.width / columns
    val cellHeight: Float get() = bounds.height / rows
}

/** The dock's row on screen: [slots] slots of [slotWidth] starting at [left]. */
class DockGeometry(val bounds: Rect, val left: Float, val slotWidth: Float, val used: Int)

/**
 * Long-press-and-drag for everything on home, in one place.
 *
 * A long press anywhere (drawer, home grid, dock, a widget) only *arms* a drag. The root of the
 * launcher watches every pointer event first ([trackDrags]), so once armed it can follow the finger
 * wherever it goes, even after the drawer it started in has slid away or the item under it has
 * been recomposed out of existence. Moving past the touch slop starts the drag; lifting without
 * moving opens the item's menu instead, through [onNoDrag].
 */
@Stable
class HomeDragState(private val slop: Float) {

    /** Where the last finger was, in root coordinates. Plain fields: written on every event. */
    private var lastPointer = Offset.Zero
    private var pointerDown = false

    var payload by mutableStateOf<DragPayload?>(null)
        private set

    /** True once the finger has moved past the slop: the ghost is showing. */
    var active by mutableStateOf(false)
        private set

    var pointer by mutableStateOf(Offset.Zero)
        private set

    private var armedAt = Offset.Zero
    private var onNoDrag: (() -> Unit)? = null

    /** Set by the launcher: what starting and finishing a drag do. */
    var onStart: (DragPayload) -> Unit = {}
    var onDrop: (DragPayload, Offset) -> Unit = { _, _ -> }

    /** Set by the screens that accept drops, each time they are laid out. */
    var grid: GridGeometry? = null
    var dock: DockGeometry? = null
    var removeZone: Rect? = null

    val armed: Boolean get() = payload != null

    fun arm(payload: DragPayload, onNoDrag: () -> Unit) {
        // A long press with no finger down (from accessibility, say) can never become a drag.
        if (!pointerDown) {
            onNoDrag()
            return
        }
        this.payload = payload
        this.onNoDrag = onNoDrag
        armedAt = lastPointer
        pointer = lastPointer
        active = false
    }

    fun cancel() {
        payload = null
        active = false
        onNoDrag = null
    }

    internal fun onPointer(position: Offset, down: Boolean) {
        lastPointer = position
        pointerDown = down
        val current = payload ?: return
        if (!active && (position - armedAt).getDistance() > slop) {
            active = true
            onStart(current)
        }
        if (active) pointer = position
        if (!down) {
            val wasActive = active
            val menu = onNoDrag
            cancel()
            if (wasActive) onDrop(current, position) else menu?.invoke()
        }
    }
}

/**
 * Feeds [state] every pointer event before anything else on screen sees it, and while a drag is
 * armed, consumes them so that the drawer, scrolling lists and widgets underneath stand aside.
 */
fun Modifier.trackDrags(state: HomeDragState): Modifier = pointerInput(state) {
    awaitPointerEventScope {
        while (true) {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            val change = event.changes.firstOrNull() ?: continue
            val wasArmed = state.armed
            state.onPointer(change.position, event.changes.any { it.pressed })
            if (wasArmed || state.armed) event.changes.forEach { it.consume() }
        }
    }
}

/**
 * Long press over something that handles its own touches, such as a hosted widget. Watches in the
 * Initial pass, before the widget's views, and only reports a press that held still.
 */
fun Modifier.detectLongPressFirst(key: Any?, onLongPress: () -> Unit): Modifier = composed {
    // Always the latest callback: it carries the widget's current size and the layout lock.
    val latest by rememberUpdatedState(onLongPress)
    detectLongPressFirstImpl(key) { latest() }
}

private fun Modifier.detectLongPressFirstImpl(key: Any?, onLongPress: () -> Unit): Modifier = pointerInput(key) {
    val slop = viewConfiguration.touchSlop
    val timeout = viewConfiguration.longPressTimeoutMillis
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        var cancelled = false
        val result = withTimeoutOrNull(timeout) {
            while (!cancelled) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val change = event.changes.firstOrNull { it.id == down.id }
                cancelled = event.changes.size > 1 || change == null || !change.pressed || change.isConsumed ||
                    (change.position - down.position).getDistance() > slop
            }
            false
        }
        // Null means the timeout ran out with the finger still down and still: a long press.
        if (result == null && !cancelled) onLongPress()
    }
}

/**
 * The cells a drop at [pointer] would land on, for the page [geometry] shows: the cell under the
 * finger for an app, and for a widget the block of its size centred on the finger. Null when the
 * finger is outside the grid.
 */
fun dropCells(payload: DragPayload, pointer: Offset, geometry: GridGeometry): io.github.sagnikdas53.umbreon.data.Cells? {
    val bounds = geometry.bounds
    if (!bounds.contains(pointer)) return null
    val fx = (pointer.x - bounds.left) / geometry.cellWidth
    val fy = (pointer.y - bounds.top) / geometry.cellHeight
    return when (payload) {
        is DragPayload.App -> io.github.sagnikdas53.umbreon.data.Cells(
            geometry.page,
            fx.toInt().coerceIn(0, geometry.columns - 1),
            fy.toInt().coerceIn(0, geometry.rows - 1),
            1,
            1,
        )
        is DragPayload.Widget -> {
            val w = payload.widget.w.coerceIn(1, geometry.columns)
            val h = payload.widget.h.coerceIn(1, geometry.rows)
            io.github.sagnikdas53.umbreon.data.Cells(
                geometry.page,
                kotlin.math.round(fx - w / 2f).toInt().coerceIn(0, geometry.columns - w),
                kotlin.math.round(fy - h / 2f).toInt().coerceIn(0, geometry.rows - h),
                w,
                h,
            )
        }
    }
}

/** The dock slot a drop at [pointer] would go into, or null when the finger is not over the dock. */
fun dropSlot(pointer: Offset, dock: DockGeometry): Int? {
    // A little slack above the dock, so the icons' labels and the gap count as the dock too.
    val bounds = dock.bounds.copy(top = dock.bounds.top - dock.slotWidth / 3)
    if (!bounds.contains(pointer)) return null
    return kotlin.math.round((pointer.x - dock.left) / dock.slotWidth).toInt().coerceIn(0, dock.used)
}

/** The dragged item under the finger: the app's icon, or a frame the size of the widget. */
@androidx.compose.runtime.Composable
fun DragGhost(drag: HomeDragState, iconSpec: io.github.sagnikdas53.umbreon.data.IconSpec, iconSizeDp: Int) {
    if (!drag.active) return
    val payload = drag.payload ?: return
    val density = androidx.compose.ui.platform.LocalDensity.current
    when (payload) {
        is DragPayload.App -> {
            val half = with(density) { (iconSizeDp.dp * 0.55f).toPx() }
            androidx.compose.foundation.layout.Box(
                Modifier
                    .offset { IntOffset((drag.pointer.x - half).roundToInt(), (drag.pointer.y - half).roundToInt()) }
                    .graphicsLayer { scaleX = 1.1f; scaleY = 1.1f; alpha = 0.9f },
            ) {
                AppIcon(payload.entry, iconSpec, Modifier.size(iconSizeDp.dp))
            }
        }
        is DragPayload.Widget -> {
            val grid = drag.grid ?: return
            val w = grid.cellWidth * payload.widget.w
            val h = grid.cellHeight * payload.widget.h
            with(density) {
                androidx.compose.foundation.layout.Box(
                    Modifier
                        .offset { IntOffset((drag.pointer.x - w / 2).roundToInt(), (drag.pointer.y - h / 2).roundToInt()) }
                        .size(w.toDp(), h.toDp())
                        .padding(4.dp)
                        .background(Color.White.copy(alpha = 0.22f), RoundedCornerShape(20.dp))
                        .border(2.dp, Color.White.copy(alpha = 0.8f), RoundedCornerShape(20.dp)),
                )
            }
        }
    }
}

/**
 * Where a drop on [cells] really ends up: that spot if it is free, otherwise the nearest free one
 * of the same size on the same page, or null when the page has no room. Shared by the highlight
 * and the drop itself, so what is shown is what happens.
 */
fun resolveDrop(
    settings: io.github.sagnikdas53.umbreon.data.UmbreonSettings,
    payload: DragPayload,
    cells: io.github.sagnikdas53.umbreon.data.Cells,
): io.github.sagnikdas53.umbreon.data.Cells? {
    val L = io.github.sagnikdas53.umbreon.data.HomeLayout
    val taken = when (payload) {
        is DragPayload.App -> L.occupied(settings, cells.page, exceptApp = payload.entry.key.serialize())
        is DragPayload.Widget -> L.occupied(settings, cells.page, exceptWidget = payload.widget.id)
    }
    if (L.isFree(cells, taken, settings.homeColumns, settings.homeRows)) return cells
    return L.findSpot(taken, cells.page, cells.w, cells.h, settings.homeColumns, settings.homeRows, cells.x, cells.y)
}
