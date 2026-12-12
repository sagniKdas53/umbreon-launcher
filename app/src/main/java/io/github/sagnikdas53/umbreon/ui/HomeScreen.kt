package io.github.sagnikdas53.umbreon.ui

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import io.github.sagnikdas53.umbreon.data.DockItem
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import io.github.sagnikdas53.umbreon.data.AppEntry
import io.github.sagnikdas53.umbreon.data.GestureType
import io.github.sagnikdas53.umbreon.data.IconSpec
import io.github.sagnikdas53.umbreon.data.SearchBarPosition
import io.github.sagnikdas53.umbreon.data.UmbreonSettings
import io.github.sagnikdas53.umbreon.widget.WidgetHostController
import android.graphics.Rect as AndroidRect

/**
 * The home screen: clock, any widgets the user added, and the dock. The wallpaper shows through
 * everything, so text here is white with a soft shadow rather than themed.
 */
@Composable
fun HomeScreen(
    settings: UmbreonSettings,
    dock: List<DockItem>,
    iconSpec: IconSpec,
    controller: WidgetHostController,
    onGesture: (GestureType) -> Unit,
    doubleTapEnabled: Boolean,
    onHomeMenu: () -> Unit,
    onAppClick: (AppEntry, AndroidRect) -> Unit,
    onAppLongClick: (AppEntry, AndroidRect) -> Unit,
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
    val swipeThreshold = with(density) { 48.dp.toPx() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(swipeThreshold) {
                detectHomeSwipes(swipeThreshold) { gesture -> onGesture(gesture) }
            }
            .pointerInput(doubleTapEnabled) {
                detectTapGestures(
                    onDoubleTap = if (doubleTapEnabled) {
                        { onGesture(GestureType.DOUBLE_TAP) }
                    } else {
                        null
                    },
                    onLongPress = {
                        // Tapping empty wallpaper gives no visual feedback, so give it a bump.
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onHomeMenu()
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
                modifier = Modifier.padding(bottom = 16.dp),
            )

            // Scrolls only when the widgets are taller than the space for them. A scroll that is
            // always on swallows every vertical drag that starts over the widget area, even with
            // nothing to scroll, so swiping up there would never reach the home gestures.
            val widgetScroll = rememberScrollState()
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(widgetScroll, enabled = widgetScroll.maxValue > 0),
                verticalArrangement = Arrangement.Top,
            ) {
                WidgetStack(
                    widgets = settings.widgets,
                    controller = controller,
                    onRemove = onRemoveWidget,
                )
            }

            if (settings.homeSearchBar && !searchAtTop) {
                HomeSearchBar(onClick = onSearchClick, modifier = Modifier.padding(bottom = 12.dp))
            }

            if (settings.showDock) {
                Dock(
                    items = dock,
                    settings = settings,
                    iconSpec = iconSpec,
                    onAppClick = onAppClick,
                    onAppLongClick = onAppLongClick,
                    onFolderClick = onFolderClick,
                    onFolderLongClick = onFolderLongClick,
                )
            }

            Spacer(Modifier.height(8.dp))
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
    onAppClick: (AppEntry, AndroidRect) -> Unit,
    onAppLongClick: (AppEntry, AndroidRect) -> Unit,
    onFolderClick: (DockItem.Group) -> Unit,
    onFolderLongClick: (DockItem.Group) -> Unit,
) {
    if (items.isEmpty()) return

    val background = settings.dockBackgroundAlpha
    val shown = items.take(settings.dockColumns)
    // Every slot is one column of a fixed grid, and the row is only as wide as the slots in use,
    // centred: three apps on a five-wide dock sit in the middle, not bunched up on the left.
    BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        val slot = (minOf(maxWidth, (settings.dockColumns * 104).dp) - 8.dp) / settings.dockColumns
        Row(
            modifier = Modifier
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
            for (item in shown) {
                when (item) {
                    is DockItem.App -> AppTile(
                        entry = item.entry,
                        spec = iconSpec,
                        iconSizeDp = settings.iconSizeDp,
                        showLabel = settings.showDockLabels,
                        onClick = { bounds -> onAppClick(item.entry, bounds) },
                        onLongClick = { bounds -> onAppLongClick(item.entry, bounds) },
                        modifier = Modifier.width(slot),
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
