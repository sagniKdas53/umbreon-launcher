package io.github.sagnikdas53.umbreon.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import io.github.sagnikdas53.umbreon.data.AppEntry
import io.github.sagnikdas53.umbreon.data.BadgeStyle
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import io.github.sagnikdas53.umbreon.data.IconCache
import io.github.sagnikdas53.umbreon.data.IconSpec
import io.github.sagnikdas53.umbreon.data.UmbreonSettings
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.toArgb

/** Unread counts to draw on icons, keyed `package/userSerial`. Empty when badges are off. */
@Immutable
data class BadgeDisplay(val counts: Map<String, Int> = emptyMap(), val style: BadgeStyle = BadgeStyle.DOT) {
    fun countFor(entry: AppEntry): Int = counts["${entry.key.packageName}/${entry.key.userSerial}"] ?: 0
}

val LocalBadges = compositionLocalOf { BadgeDisplay() }

/** Serialised keys of apps to mark as new in the drawer. */
val LocalNewApps = compositionLocalOf { emptySet<String>() }

val LocalIconCache = staticCompositionLocalOf<IconCache> {
    error("No IconCache provided")
}

/**
 * The icon rendering parameters for the current settings and theme. Icons are rasterised a little
 * larger than they are drawn so they stay crisp while an app-open animation scales them up.
 */
@Composable
fun rememberIconSpec(settings: UmbreonSettings): IconSpec {
    val density = LocalDensity.current
    val foreground = MaterialTheme.colorScheme.onSecondaryContainer.toArgb()
    val background = MaterialTheme.colorScheme.secondaryContainer.toArgb()
    val sizePx = with(density) { (settings.iconSizeDp.dp.toPx() * 1.25f).toInt() }
    return remember(sizePx, settings.iconShape, settings.themedIcons, foreground, background, settings.iconPack) {
        IconSpec(
            sizePx = sizePx,
            shape = settings.iconShape,
            themed = settings.themedIcons,
            themeForeground = foreground,
            themeBackground = background,
            iconPack = settings.iconPack,
        )
    }
}
