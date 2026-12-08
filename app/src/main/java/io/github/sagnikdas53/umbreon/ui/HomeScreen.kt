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
            Spacer(Modifier.height(28.dp))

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

            if (settings.homeSearchBar) {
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

@Composable
private fun HomeSearchBar(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(Color.White.copy(alpha = 0.16f))
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 12.dp),
    ) {
        Icon(Icons.Default.Search, contentDescription = null, tint = Color.White)
        Text("Search", style = MaterialTheme.typography.bodyLarge, color = Color.White.copy(alpha = 0.85f))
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
    if (items.isEmpty()) {
        if (settings.showDockHint) {
            Text(
                text = "Swipe up for your apps · long-press to add favourites here",
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.7f),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
            )
        }
        return
    }

    val background = settings.dockBackgroundAlpha
    // Centred and capped so the dock does not spread five icons across a tablet in landscape.
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Row(
            modifier = Modifier
                .widthIn(max = (settings.dockColumns * 104).dp)
                .fillMaxWidth()
                .then(
                    if (background > 0) {
                        Modifier
                            .clip(RoundedCornerShape(24.dp))
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = background / 100f))
                            .padding(vertical = 4.dp)
                    } else {
                        Modifier
                    }
                ),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            val labelColor = if (background >= 60) MaterialTheme.colorScheme.onSurface else Color.White
            for (item in items.take(settings.dockColumns)) {
                when (item) {
                    is DockItem.App -> AppTile(
                        entry = item.entry,
                        spec = iconSpec,
                        iconSizeDp = settings.iconSizeDp,
                        showLabel = settings.showDockLabels,
                        onClick = { bounds -> onAppClick(item.entry, bounds) },
                        onLongClick = { bounds -> onAppLongClick(item.entry, bounds) },
                        modifier = Modifier.weight(1f),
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
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            // Keep the pinned apps aligned to a fixed grid instead of stretching across the screen.
            repeat((settings.dockColumns - items.size).coerceAtLeast(0)) {
                Spacer(Modifier.weight(1f))
            }
        }
    }
}
