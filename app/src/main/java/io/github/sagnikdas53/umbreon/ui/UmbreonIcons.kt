package io.github.sagnikdas53.umbreon.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/**
 * The few icons Umbreon needs beyond the Material core set.
 *
 * Drawn from path data here rather than pulled in from `material-icons-extended`, which would add
 * several megabytes of icons to the build for the handful actually used.
 */
internal object UmbreonIcons {

    /** Material "Wallpaper" (Apache 2.0). */
    val Wallpaper: ImageVector by lazy {
        icon(
            "Wallpaper",
            "M4,4h7L11,2L4,2c-1.1,0 -2,0.9 -2,2v7h2L4,4zM10,13l-4,5h12l-3,-4 -2.03,2.71L10,13z" +
                "M17,8.5c0,-0.83 -0.67,-1.5 -1.5,-1.5S14,7.67 14,8.5s0.67,1.5 1.5,1.5S17,9.33 17,8.5z" +
                "M20,2h-7v2h7v7h2L22,4c0,-1.1 -0.9,-2 -2,-2zM20,20h-7v2h7c1.1,0 2,-0.9 2,-2v-7h-2v7z" +
                "M4,13L2,13v7c0,1.1 0.9,2 2,2h7v-2L4,20v-7z",
        )
    }

    private fun icon(name: String, pathData: String): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).addPath(pathData = addPathNodes(pathData), fill = SolidColor(Color.Black)).build()
}
