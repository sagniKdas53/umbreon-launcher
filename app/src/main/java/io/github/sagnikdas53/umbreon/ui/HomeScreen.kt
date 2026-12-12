package io.github.sagnikdas53.umbreon.ui

import android.appwidget.AppWidgetProviderInfo
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.sagnikdas53.umbreon.data.AppEntry
import io.github.sagnikdas53.umbreon.data.Cells
import io.github.sagnikdas53.umbreon.data.DockItem
import io.github.sagnikdas53.umbreon.data.GestureType
import io.github.sagnikdas53.umbreon.data.HomeLayout
import io.github.sagnikdas53.umbreon.data.IconSpec
import io.github.sagnikdas53.umbreon.data.SearchBarPosition
import io.github.sagnikdas53.umbreon.data.UmbreonSettings
import io.github.sagnikdas53.umbreon.data.WidgetEntry
import io.github.sagnikdas53.umbreon.widget.WidgetHostController
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.ceil
import kotlin.math.roundToInt
import android.graphics.Rect as AndroidRect

/**
 * The home screen: the clock, a grid of pages holding apps and widgets, and the dock. The
 * wallpaper shows through everything, so text here is white with a soft shadow rather than themed.
 *
 * Swiping left and right turns pages; past the first or last page, the swipe runs its gesture as
 * before. With one page, every swipe is a gesture.
 */
@Composable
fun HomeScreen(
    settings: UmbreonSettings,
    dock: List<DockItem>,
    homeEntries: Map<String, AppEntry>,
    iconSpec: IconSpec,
    controller: WidgetHostController,
    drag: HomeDragState,
    resizingWidget: Int?,
    onResizeDone: () -> Unit,
    onPlaceWidget: (Int, Cells) -> Boolean,
    onGesture: (GestureType) -> Unit,
    doubleTapEnabled: Boolean,
    onHomeMenu: () -> Unit,
    onAppClick: (AppEntry, AndroidRect) -> Unit,
    onAppLongClick: (AppEntry, AndroidRect, DragSource) -> Unit,
    onWidgetLongPress: (WidgetEntry) -> Unit,
    onRemoveWidget: (Int) -> Unit,
    onClockClick: () -> Unit,
    onDateClick: () -> Unit,
    modifier: Modifier = Modifier,
    onFolderClick: (DockItem.Group) -> Unit = {},
    onFolderLongClick: (DockItem.Group) -> Unit = {},
    onSearchClick: () -> Unit = {},
) {
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val swipeThreshold = with(density) { 48.dp.toPx() }

    val pages = HomeLayout.pageCount(settings)
    // While something is being dragged there is one more, empty page to drop it on.
    val shownPages = if (drag.active) pages + 1 else pages
    val pager = rememberPagerState { shownPages }

    val handleGesture: (GestureType) -> Unit = { gesture ->
        val page = pager.currentPage
        when {
            gesture == GestureType.SWIPE_LEFT && page < pages - 1 -> scope.launch { pager.animateScrollToPage(page + 1) }
            gesture == GestureType.SWIPE_RIGHT && page > 0 -> scope.launch { pager.animateScrollToPage(page - 1) }
            else -> onGesture(gesture)
        }
    }
    // The pointer handlers below outlive recompositions; they must call the latest callbacks, which
    // know the current page count, resize state and so on.
    val latestGesture by rememberUpdatedState(handleGesture)
    val latestOnGesture by rememberUpdatedState(onGesture)
    val latestResizeDone by rememberUpdatedState(onResizeDone)
    val latestHomeMenu by rememberUpdatedState(onHomeMenu)

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(swipeThreshold) {
                detectHomeSwipes(swipeThreshold) { gesture -> latestGesture(gesture) }
            }
            .pointerInput(doubleTapEnabled, resizingWidget) {
                detectTapGestures(
                    onTap = if (resizingWidget != null) {
                        { latestResizeDone() }
                    } else {
                        null
                    },
                    onDoubleTap = if (doubleTapEnabled) {
                        { latestOnGesture(GestureType.DOUBLE_TAP) }
                    } else {
                        null
                    },
                    // While resizing, a slow start on a handle must not open the home menu.
                    onLongPress = if (resizingWidget == null) {
                        {
                            // Tapping empty wallpaper gives no visual feedback, so give it a bump.
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            latestHomeMenu()
                        }
                    } else {
                        null
                    },
                )
            },
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.systemBars)
                .padding(horizontal = 16.dp),
        ) {
            val searchAtTop = settings.homeSearchBar && settings.searchBarPosition == SearchBarPosition.TOP
            if (searchAtTop) {
                HomeSearchBar(onClick = onSearchClick, modifier = Modifier.padding(top = 8.dp, bottom = 4.dp))
            }

            Spacer(Modifier.height(if (searchAtTop) 16.dp else 28.dp))

            ClockPanel(
                showClock = settings.showClock,
                showDate = settings.showDate,
                format = settings.clockFormat,
                onClockClick = onClockClick,
                onDateClick = onDateClick,
                modifier = Modifier.padding(bottom = 8.dp),
            )

            var gridBounds by remember { mutableStateOf(Rect.Zero) }
            SideEffect {
                drag.grid = GridGeometry(gridBounds, settings.homeColumns, settings.homeRows, pager.currentPage)
            }

            Box(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .onPlaced { gridBounds = it.boundsInRoot() },
            ) {
                HorizontalPager(
                    state = pager,
                    // Pages turn with the home swipe gestures above, which also run the gestures
                    // bound to swiping left and right once there is no page further that way.
                    userScrollEnabled = false,
                    key = { it },
                    modifier = Modifier.fillMaxSize(),
                ) { page ->
                    HomePage(
                        page = page,
                        settings = settings,
                        homeEntries = homeEntries,
                        iconSpec = iconSpec,
                        controller = controller,
                        drag = drag,
                        resizingWidget = resizingWidget,
                        onPlaceWidget = onPlaceWidget,
                        onResizeDone = onResizeDone,
                        onAppClick = onAppClick,
                        onAppLongClick = onAppLongClick,
                        onWidgetLongPress = onWidgetLongPress,
                        onRemoveWidget = onRemoveWidget,
                    )
                }
                DropHighlight(drag, settings)
                EdgePager(drag, pager.currentPage, shownPages) { target ->
                    scope.launch { pager.animateScrollToPage(target) }
                }
            }

            WidgetAutoPlacer(settings, controller, gridBounds, pager.currentPage, onPlaceWidget)

            if (shownPages > 1) PageDots(count = shownPages, current = pager.currentPage)

            if (settings.homeSearchBar && !searchAtTop) {
                HomeSearchBar(onClick = onSearchClick, modifier = Modifier.padding(top = 4.dp, bottom = 12.dp))
            }

            if (settings.showDock) {
                Dock(
                    items = dock,
                    settings = settings,
                    iconSpec = iconSpec,
                    drag = drag,
                    onAppClick = onAppClick,
                    onAppLongClick = { entry, bounds -> onAppLongClick(entry, bounds, DragSource.DOCK) },
                    onFolderClick = onFolderClick,
                    onFolderLongClick = onFolderLongClick,
                )
            }

            Spacer(Modifier.height(8.dp))
        }

        RemoveZone(drag, Modifier.align(Alignment.TopCenter))
    }
}

/** One page of the grid: apps and widgets, each at its cells. */
@Composable
private fun HomePage(
    page: Int,
    settings: UmbreonSettings,
    homeEntries: Map<String, AppEntry>,
    iconSpec: IconSpec,
    controller: WidgetHostController,
    drag: HomeDragState,
    resizingWidget: Int?,
    onPlaceWidget: (Int, Cells) -> Boolean,
    onResizeDone: () -> Unit,
    onAppClick: (AppEntry, AndroidRect) -> Unit,
    onAppLongClick: (AppEntry, AndroidRect, DragSource) -> Unit,
    onWidgetLongPress: (WidgetEntry) -> Unit,
    onRemoveWidget: (Int) -> Unit,
) {
    val generation by controller.providerGeneration.collectAsStateWithLifecycle()
    val dragged = drag.payload.takeIf { drag.active }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val cellWidth = maxWidth / settings.homeColumns
        val cellHeight = maxHeight / settings.homeRows

        for (widget in settings.widgets) {
            if (!widget.placed || widget.page != page) continue
            key("w", widget.id) {
                val beingDragged = (dragged as? DragPayload.Widget)?.widget?.id == widget.id
                val width = cellWidth * widget.w
                val height = cellHeight * widget.h
                Box(
                    Modifier
                        .offset(cellWidth * widget.x, cellHeight * widget.y)
                        .size(width, height)
                        .padding(4.dp)
                        .alpha(if (beingDragged) 0.35f else 1f)
                        .detectLongPressFirst(widget.id) { onWidgetLongPress(widget) },
                ) {
                    HostedWidget(
                        widget = widget,
                        controller = controller,
                        generation = generation,
                        width = width - 8.dp,
                        height = height - 8.dp,
                        onRemove = onRemoveWidget,
                    )
                }
                if (resizingWidget == widget.id) {
                    ResizeFrame(
                        widget = widget,
                        info = remember(widget.id, generation) { controller.providerInfo(widget.id) },
                        cellWidth = with(LocalDensity.current) { cellWidth.toPx() },
                        cellHeight = with(LocalDensity.current) { cellHeight.toPx() },
                        columns = settings.homeColumns,
                        rows = settings.homeRows,
                        onResize = { cells -> onPlaceWidget(widget.id, cells) },
                        onDone = onResizeDone,
                    )
                }
            }
        }

        for (app in settings.homeApps) {
            if (app.page != page) continue
            val entry = homeEntries[app.key] ?: continue
            key("a", app.key) {
                val beingDragged = (dragged as? DragPayload.App)?.let {
                    it.source == DragSource.HOME && it.entry.key == entry.key
                } == true
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .offset(cellWidth * app.x, cellHeight * app.y)
                        .size(cellWidth, cellHeight)
                        .alpha(if (beingDragged) 0.35f else 1f),
                ) {
                    AppTile(
                        entry = entry,
                        spec = iconSpec,
                        iconSizeDp = settings.iconSizeDp,
                        showLabel = settings.showHomeLabels,
                        onClick = { bounds -> onAppClick(entry, bounds) },
                        onLongClick = { bounds -> onAppLongClick(entry, bounds, DragSource.HOME) },
                        labelColor = Color.White,
                        labelShadow = true,
                    )
                }
            }
        }
    }
}

/** Where the dragged item would land, drawn over the grid while a drag is on. */
@Composable
private fun DropHighlight(drag: HomeDragState, settings: UmbreonSettings) {
    val raw by remember(drag) {
        derivedStateOf {
            val payload = drag.payload
            val geometry = drag.grid
            if (!drag.active || payload == null || geometry == null) null
            else dropCells(payload, drag.pointer, geometry)?.let { it to geometry }
        }
    }
    // Only recomputed when the cell under the finger changes, not on every pixel of movement.
    val target = remember(raw, settings) {
        val (cells, geometry) = raw ?: return@remember null
        val payload = drag.payload ?: return@remember null
        resolveDrop(settings, payload, cells)?.let { it to geometry }
    }
    val (cells, geometry) = target ?: return
    val density = LocalDensity.current
    with(density) {
        Box(
            Modifier
                .offset { IntOffset((cells.x * geometry.cellWidth).roundToInt(), (cells.y * geometry.cellHeight).roundToInt()) }
                .size((cells.w * geometry.cellWidth).toDp(), (cells.h * geometry.cellHeight).toDp())
                .padding(4.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color.White.copy(alpha = 0.18f))
                .border(1.5.dp, Color.White.copy(alpha = 0.6f), RoundedCornerShape(16.dp)),
        )
    }
}

/** Holding a dragged item at the left or right edge turns the page after a moment. */
@Composable
private fun EdgePager(drag: HomeDragState, current: Int, count: Int, onTurn: (Int) -> Unit) {
    val density = LocalDensity.current
    val edge = with(density) { 32.dp.toPx() }
    val side by remember(drag) {
        derivedStateOf {
            val geometry = drag.grid
            val b = geometry?.bounds
            // The grid stops short of the screen edges, so the zones run out to the edges.
            if (!drag.active || b == null || drag.pointer.y < b.top || drag.pointer.y > b.bottom) 0
            else when {
                drag.pointer.x < geometry.bounds.left + edge -> -1
                drag.pointer.x > geometry.bounds.right - edge -> 1
                else -> 0
            }
        }
    }
    LaunchedEffect(side, current, count) {
        if (side == 0) return@LaunchedEffect
        delay(650)
        val target = (current + side).coerceIn(0, count - 1)
        if (target != current) onTurn(target)
    }
}

/**
 * Gives widgets without a spot one: ones just added, or from the old stacked layout. Sized from
 * the cells the provider asks for (Android 12+) or its minimum size, on the page in view if there
 * is room, otherwise the first page with room, otherwise a new page.
 */
@Composable
private fun WidgetAutoPlacer(
    settings: UmbreonSettings,
    controller: WidgetHostController,
    gridBounds: Rect,
    currentPage: Int,
    onPlaceWidget: (Int, Cells) -> Boolean,
) {
    val density = LocalDensity.current
    val unplaced = settings.widgets.filter { !it.placed }
    LaunchedEffect(unplaced, gridBounds.width, gridBounds.height) {
        if (unplaced.isEmpty() || gridBounds.width <= 0f || gridBounds.height <= 0f) return@LaunchedEffect
        val columns = settings.homeColumns
        val rows = settings.homeRows
        val cellW = with(density) { (gridBounds.width / columns).toDp().value }
        val cellH = with(density) { (gridBounds.height / rows).toDp().value }
        // [settings] is the snapshot from before this loop, so remember what it places as it goes.
        val placedNow = mutableListOf<Cells>()
        for (widget in unplaced) {
            val info = controller.providerInfo(widget.id)
            val (w, h) = widgetSpan(info, widget.heightDp, cellW, cellH, columns, rows, density.density)
            val pages = maxOf(HomeLayout.pageCount(settings), (placedNow.maxOfOrNull { it.page } ?: -1) + 1)
            val order = listOf(currentPage) + (0..pages).filter { it != currentPage }
            for (page in order) {
                val taken = HomeLayout.occupied(settings, page) + placedNow.filter { it.page == page }
                val spot = HomeLayout.findSpot(taken, page, w, h, columns, rows)
                if (spot != null && onPlaceWidget(widget.id, spot)) {
                    placedNow += spot
                    break
                }
            }
        }
    }
}

/** How many cells a new widget takes: what the provider asks for, within the grid. */
internal fun widgetSpan(
    info: AppWidgetProviderInfo?,
    heightDp: Int,
    cellWidthDp: Float,
    cellHeightDp: Float,
    columns: Int,
    rows: Int,
    density: Float,
): Pair<Int, Int> {
    if (info == null) return columns to 2.coerceAtMost(rows)
    var w = 0
    var h = 0
    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
        w = info.targetCellWidth
        h = info.targetCellHeight
    }
    // A cell's padding is 8 dp of the widget's room; the provider's sizes are in pixels.
    if (w <= 0) w = ceil((info.minWidth / density + 8f) / cellWidthDp).toInt()
    if (h <= 0) h = ceil((maxOf(info.minHeight / density, heightDp.toFloat()) + 8f) / cellHeightDp).toInt()
    return w.coerceIn(1, columns) to h.coerceIn(1, rows)
}

/**
 * Handles on the edges of a widget being resized. Dragging one moves that edge by whole cells;
 * letting go keeps the new size if it fits, and snaps back if it would overlap something.
 */
@Composable
private fun ResizeFrame(
    widget: WidgetEntry,
    info: AppWidgetProviderInfo?,
    cellWidth: Float,
    cellHeight: Float,
    columns: Int,
    rows: Int,
    onResize: (Cells) -> Boolean,
    onDone: () -> Unit,
) {
    val mode = info?.resizeMode ?: (AppWidgetProviderInfo.RESIZE_HORIZONTAL or AppWidgetProviderInfo.RESIZE_VERTICAL)
    // Providers that declare no resizing still get it: a launcher that refuses is the complaint.
    val horizontal = mode == AppWidgetProviderInfo.RESIZE_NONE || mode and AppWidgetProviderInfo.RESIZE_HORIZONTAL != 0
    val vertical = mode == AppWidgetProviderInfo.RESIZE_NONE || mode and AppWidgetProviderInfo.RESIZE_VERTICAL != 0
    var preview by remember(widget) { mutableStateOf(widget.cells) }
    val density = LocalDensity.current
    val accent = MaterialTheme.colorScheme.primary

    with(density) {
        Box(
            Modifier
                .offset { IntOffset((preview.x * cellWidth).roundToInt(), (preview.y * cellHeight).roundToInt()) }
                .size((preview.w * cellWidth).toDp(), (preview.h * cellHeight).toDp())
                .padding(2.dp)
                .border(2.dp, Color.White.copy(alpha = 0.9f), RoundedCornerShape(20.dp)),
        ) {
            @Composable
            fun Handle(alignment: Alignment, dxEdge: Int, dyEdge: Int) {
                var dx by remember { mutableStateOf(0f) }
                var dy by remember { mutableStateOf(0f) }
                Box(
                    Modifier
                        .align(alignment)
                        .size(28.dp)
                        .pointerInput(widget, dxEdge, dyEdge) {
                            detectDragGestures(
                                onDragStart = { dx = 0f; dy = 0f },
                                onDragEnd = {
                                    if (!onResize(preview)) preview = widget.cells
                                },
                                onDragCancel = { preview = widget.cells },
                            ) { change, amount ->
                                change.consume()
                                dx += amount.x
                                dy += amount.y
                                val stepX = (dx / cellWidth).roundToInt()
                                val stepY = (dy / cellHeight).roundToInt()
                                val base = widget.cells
                                var c = base
                                if (dxEdge < 0) {
                                    val x = (base.x + stepX).coerceIn(0, base.x + base.w - 1)
                                    c = c.copy(x = x, w = base.x + base.w - x)
                                } else if (dxEdge > 0) {
                                    c = c.copy(w = (base.w + stepX).coerceIn(1, columns - base.x))
                                }
                                if (dyEdge < 0) {
                                    val y = (base.y + stepY).coerceIn(0, base.y + base.h - 1)
                                    c = c.copy(y = y, h = base.y + base.h - y)
                                } else if (dyEdge > 0) {
                                    c = c.copy(h = (base.h + stepY).coerceIn(1, rows - base.y))
                                }
                                preview = c
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(Modifier.size(16.dp).clip(CircleShape).background(Color.White).padding(3.dp).clip(CircleShape).background(accent))
                }
            }
            if (horizontal) {
                Handle(Alignment.CenterStart, -1, 0)
                Handle(Alignment.CenterEnd, 1, 0)
            }
            if (vertical) {
                Handle(Alignment.TopCenter, 0, -1)
                Handle(Alignment.BottomCenter, 0, 1)
            }
        }
    }
}

/** Shown at the top while an item from home or the dock is dragged: drop it here to remove it. */
@Composable
private fun RemoveZone(drag: HomeDragState, modifier: Modifier = Modifier) {
    val payload = drag.payload
    val show = drag.active && payload != null &&
        !(payload is DragPayload.App && payload.source == DragSource.DRAWER)
    if (!show) {
        SideEffect { drag.removeZone = null }
        return
    }
    val hovering by remember(drag) { derivedStateOf { drag.removeZone?.contains(drag.pointer) == true } }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .windowInsetsPadding(WindowInsets.systemBars)
            .padding(top = 8.dp)
            .onPlaced { drag.removeZone = it.boundsInRoot().let { r -> r.copy(top = 0f, bottom = r.bottom + 24f) } }
            .clip(RoundedCornerShape(24.dp))
            .background(if (hovering) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(horizontal = 20.dp, vertical = 10.dp),
    ) {
        val tint = if (hovering) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurface
        Icon(Icons.Default.Delete, contentDescription = null, tint = tint)
        Text("Remove", color = tint, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun PageDots(count: Int, current: Int) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
    ) {
        repeat(count) { index ->
            Box(
                Modifier
                    .size(if (index == current) 8.dp else 6.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = if (index == current) 0.95f else 0.45f)),
            )
        }
    }
}

/**
 * A themed pill rather than a translucent white one: white at 16% vanished on light wallpapers.
 * The theme's own surface and text colours keep it readable on any wallpaper.
 */
@Composable
private fun HomeSearchBar(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(colors.surfaceContainerHigh.copy(alpha = 0.92f))
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 12.dp),
    ) {
        Icon(Icons.Default.Search, contentDescription = null, tint = colors.onSurfaceVariant)
        Text("Search", style = MaterialTheme.typography.bodyLarge, color = colors.onSurfaceVariant)
    }
}

@Composable
private fun Dock(
    items: List<DockItem>,
    settings: UmbreonSettings,
    iconSpec: IconSpec,
    drag: HomeDragState,
    onAppClick: (AppEntry, AndroidRect) -> Unit,
    onAppLongClick: (AppEntry, AndroidRect) -> Unit,
    onFolderClick: (DockItem.Group) -> Unit,
    onFolderLongClick: (DockItem.Group) -> Unit,
) {
    val background = settings.dockBackgroundAlpha
    val shown = items.take(settings.dockColumns)
    val density = LocalDensity.current
    // Every slot is one column of a fixed grid, and the row is only as wide as the slots in use,
    // centred: three apps on a five-wide dock sit in the middle, not bunched up on the left.
    BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        val slot = (minOf(maxWidth, (settings.dockColumns * 104).dp) - 8.dp) / settings.dockColumns
        val slotPx = with(density) { slot.toPx() }
        var rowBounds by remember { mutableStateOf(Rect.Zero) }
        var boxBounds by remember { mutableStateOf(Rect.Zero) }
        SideEffect {
            // An empty dock still takes drops: one slot-high band across the middle of its space.
            drag.dock = if (shown.isEmpty()) {
                DockGeometry(
                    boxBounds.copy(top = boxBounds.bottom - slotPx),
                    boxBounds.center.x - slotPx / 2,
                    slotPx,
                    0,
                )
            } else {
                DockGeometry(rowBounds, rowBounds.left, slotPx, shown.size)
            }
        }
        Box(Modifier.fillMaxWidth().height(if (shown.isEmpty()) 24.dp else 0.dp).onPlaced { boxBounds = it.boundsInRoot() })
        if (shown.isEmpty()) return@BoxWithConstraints
        Row(
            modifier = Modifier
                .onPlaced { rowBounds = it.boundsInRoot() }
                .then(
                    if (background > 0) {
                        Modifier
                            .clip(RoundedCornerShape(24.dp))
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = background / 100f))
                            .padding(vertical = 4.dp, horizontal = 4.dp)
                    } else {
                        Modifier
                    }
                ),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.Bottom,
        ) {
            val labelColor = if (background >= 60) MaterialTheme.colorScheme.onSurface else Color.White
            val draggedKey = (drag.payload as? DragPayload.App)
                ?.takeIf { drag.active && it.source == DragSource.DOCK }?.entry?.key
            for (item in shown) {
                when (item) {
                    is DockItem.App -> AppTile(
                        entry = item.entry,
                        spec = iconSpec,
                        iconSizeDp = settings.iconSizeDp,
                        showLabel = settings.showDockLabels,
                        onClick = { bounds -> onAppClick(item.entry, bounds) },
                        onLongClick = { bounds -> onAppLongClick(item.entry, bounds) },
                        modifier = Modifier.width(slot).alpha(if (item.entry.key == draggedKey) 0.35f else 1f),
                        labelColor = labelColor,
                        labelShadow = background < 60,
                    )
                    is DockItem.Group -> FolderTile(
                        folder = item,
                        spec = iconSpec,
                        iconSizeDp = settings.iconSizeDp,
                        shape = settings.folderShape,
                        showLabel = settings.showDockLabels,
                        labelColor = labelColor,
                        onClick = { onFolderClick(item) },
                        onLongClick = { onFolderLongClick(item) },
                        modifier = Modifier.width(slot),
                    )
                }
            }
        }
    }
}
