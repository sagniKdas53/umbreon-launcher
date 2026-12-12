package io.github.sagnikdas53.umbreon.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import io.github.sagnikdas53.umbreon.data.ColorSource
import io.github.sagnikdas53.umbreon.data.ThemeMode
import androidx.compose.runtime.remember
import io.github.sagnikdas53.umbreon.data.UmbreonSettings

// Fallback palette for devices without Material You: Umbreon's night-black and ring-gold.
private val Gold = Color(0xFFF2C94C)
private val GoldDim = Color(0xFF8A6D14)
private val Night = Color(0xFF12121A)
private val NightSurface = Color(0xFF1C1C27)

private val UmbreonDark = darkColorScheme(
    primary = Gold,
    onPrimary = Color(0xFF221B00),
    primaryContainer = GoldDim,
    onPrimaryContainer = Color(0xFFFFE18A),
    secondary = Color(0xFFCFC7A6),
    secondaryContainer = Color(0xFF3B3A2E),
    onSecondaryContainer = Color(0xFFEDE4C2),
    background = Night,
    onBackground = Color(0xFFE6E1E9),
    surface = Night,
    onSurface = Color(0xFFE6E1E9),
    surfaceVariant = NightSurface,
    onSurfaceVariant = Color(0xFFCAC4CF),
    outline = Color(0xFF938F99),
)

private val UmbreonLight = lightColorScheme(
    primary = Color(0xFF6C5B00),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFAE28A),
    onPrimaryContainer = Color(0xFF211B00),
    secondary = Color(0xFF645F41),
    secondaryContainer = Color(0xFFEBE3BE),
    onSecondaryContainer = Color(0xFF1F1C05),
    background = Color(0xFFFFFBF2),
    onBackground = Color(0xFF1D1B16),
    surface = Color(0xFFFFFBF2),
    onSurface = Color(0xFF1D1B16),
    outline = Color(0xFF7C7767),
)

@Composable
fun UmbreonTheme(
    settings: UmbreonSettings,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val dark = when (settings.themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK, ThemeMode.BLACK -> true
    }
    val context = LocalContext.current

    var scheme = when {
        settings.colorSource == ColorSource.WALLPAPER && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        settings.colorSource == ColorSource.CUSTOM ->
            remember(settings.customColor, dark) { seedColorScheme(settings.customColor, dark) }
        else -> if (dark) UmbreonDark else UmbreonLight
    }

    // True black for OLED panels: the drawer becomes indistinguishable from a powered-off pixel.
    if (settings.themeMode == ThemeMode.BLACK) {
        scheme = scheme.copy(
            background = Color.Black,
            surface = Color.Black,
            surfaceContainer = Color(0xFF0A0A0A),
            surfaceContainerHigh = Color(0xFF141414),
            surfaceContainerHighest = Color(0xFF1C1C1C),
            surfaceContainerLow = Color(0xFF050505),
            surfaceContainerLowest = Color.Black,
        )
    }

    MaterialTheme(colorScheme = scheme, content = content)
}
