package io.github.sagnikdas53.umbreon.ui

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
    favorites: List<AppEntry>,
    iconSpec: IconSpec,
    controller: WidgetHostController,
    onOpenDrawer: () -> Unit,
    onHomeMenu: () -> Unit,
    onAppClick: (AppEntry, AndroidRect) -> Unit,
    onAppLongClick: (AppEntry, AndroidRect) -> Unit,
    onRemoveWidget: (Int) -> Unit,
    onClockClick: () -> Unit,
    onDateClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val swipeThreshold = with(density) { 48.dp.toPx() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(swipeThreshold) {
                var travelled = 0f
                detectVerticalDragGestures(
                    onDragStart = { travelled = 0f },
                    onDragEnd = {
                        // Up anywhere on the home screen opens the drawer; so does a pull down,
                        // which is the muscle memory people bring from search-first launchers.
                        if (kotlin.math.abs(travelled) > swipeThreshold) onOpenDrawer()
                    },
                    onVerticalDrag = { _, amount -> travelled += amount },
                )
            }
            .pointerInput(Unit) {
                detectTapGestures(
                    onLongPress = {
                        // Tapping empty wallpaper gives no visual feedback, so give it a bump.
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onHomeMenu()
                    }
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

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.Top,
            ) {
                WidgetStack(
                    widgets = settings.widgets,
                    controller = controller,
                    onRemove = onRemoveWidget,
                )
            }

            if (settings.showDock) {
                Dock(
                    favorites = favorites,
                    settings = settings,
                    iconSpec = iconSpec,
                    onAppClick = onAppClick,
                    onAppLongClick = onAppLongClick,
                )
            }

            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun Dock(
    favorites: List<AppEntry>,
    settings: UmbreonSettings,
    iconSpec: IconSpec,
    onAppClick: (AppEntry, AndroidRect) -> Unit,
    onAppLongClick: (AppEntry, AndroidRect) -> Unit,
) {
    if (favorites.isEmpty()) {
        Text(
            text = "Swipe up for your apps · long-press to add favourites here",
            style = MaterialTheme.typography.labelMedium,
            color = Color.White.copy(alpha = 0.7f),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
        )
        return
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        for (entry in favorites.take(settings.dockColumns)) {
            AppTile(
                entry = entry,
                spec = iconSpec,
                iconSizeDp = settings.iconSizeDp,
                showLabel = settings.showDockLabels,
                onClick = { bounds -> onAppClick(entry, bounds) },
                onLongClick = { bounds -> onAppLongClick(entry, bounds) },
                modifier = Modifier.weight(1f),
                labelColor = Color.White,
                labelShadow = true,
            )
        }
        // Keep the pinned apps aligned to a fixed grid instead of stretching across the screen.
        repeat((settings.dockColumns - favorites.size).coerceAtLeast(0)) {
            Spacer(Modifier.weight(1f))
        }
    }
}
