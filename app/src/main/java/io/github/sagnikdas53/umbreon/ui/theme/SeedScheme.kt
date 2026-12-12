package io.github.sagnikdas53.umbreon.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.core.graphics.ColorUtils
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * A Material 3 colour scheme grown from one colour the person picked.
 *
 * The same idea as Material You's tonal palettes, without pulling in a colour library: the seed's
 * hue is kept, and each role takes a fixed lightness (CIE L*, so "tone 40" is equally dark for
 * every hue) and a chroma suited to it. Roles and tones follow the Material 3 baseline.
 */
internal fun seedColorScheme(seed: Int, dark: Boolean): ColorScheme {
    val lab = DoubleArray(3)
    ColorUtils.colorToLAB(seed, lab)
    val hue = atan2(lab[2], lab[1])
    val chroma = hypot(lab[1], lab[2])

    val primary = Palette(hue, chroma.coerceAtLeast(36.0))
    val secondary = Palette(hue, 16.0)
    val tertiary = Palette(hue + Math.toRadians(60.0), 24.0)
    val neutral = Palette(hue, 4.0)
    val neutralVariant = Palette(hue, 8.0)

    return if (dark) {
        darkColorScheme(
            primary = primary(80), onPrimary = primary(20),
            primaryContainer = primary(30), onPrimaryContainer = primary(90),
            inversePrimary = primary(40),
            secondary = secondary(80), onSecondary = secondary(20),
            secondaryContainer = secondary(30), onSecondaryContainer = secondary(90),
            tertiary = tertiary(80), onTertiary = tertiary(20),
            tertiaryContainer = tertiary(30), onTertiaryContainer = tertiary(90),
            background = neutral(6), onBackground = neutral(90),
            surface = neutral(6), onSurface = neutral(90),
            surfaceVariant = neutralVariant(30), onSurfaceVariant = neutralVariant(80),
            surfaceTint = primary(80),
            inverseSurface = neutral(90), inverseOnSurface = neutral(20),
            outline = neutralVariant(60), outlineVariant = neutralVariant(30),
            surfaceBright = neutral(24), surfaceDim = neutral(6),
            surfaceContainerLowest = neutral(4), surfaceContainerLow = neutral(10),
            surfaceContainer = neutral(12), surfaceContainerHigh = neutral(17),
            surfaceContainerHighest = neutral(22),
        )
    } else {
        lightColorScheme(
            primary = primary(40), onPrimary = primary(100),
            primaryContainer = primary(90), onPrimaryContainer = primary(10),
            inversePrimary = primary(80),
            secondary = secondary(40), onSecondary = secondary(100),
            secondaryContainer = secondary(90), onSecondaryContainer = secondary(10),
            tertiary = tertiary(40), onTertiary = tertiary(100),
            tertiaryContainer = tertiary(90), onTertiaryContainer = tertiary(10),
            background = neutral(98), onBackground = neutral(10),
            surface = neutral(98), onSurface = neutral(10),
            surfaceVariant = neutralVariant(90), onSurfaceVariant = neutralVariant(30),
            surfaceTint = primary(40),
            inverseSurface = neutral(20), inverseOnSurface = neutral(95),
            outline = neutralVariant(50), outlineVariant = neutralVariant(80),
            surfaceBright = neutral(98), surfaceDim = neutral(87),
            surfaceContainerLowest = neutral(100), surfaceContainerLow = neutral(96),
            surfaceContainer = neutral(94), surfaceContainerHigh = neutral(92),
            surfaceContainerHighest = neutral(90),
        )
    }
}

/** One hue at one chroma, at any tone. Chroma is eased off near black and white to stay in gamut. */
private class Palette(private val hue: Double, private val chroma: Double) {
    operator fun invoke(tone: Int): Color {
        val edge = minOf(tone, 100 - tone).coerceAtLeast(0) / 50.0
        val c = chroma * minOf(1.0, edge * 1.6)
        val argb = ColorUtils.LABToColor(tone.toDouble(), c * cos(hue), c * sin(hue))
        return Color(argb)
    }
}
