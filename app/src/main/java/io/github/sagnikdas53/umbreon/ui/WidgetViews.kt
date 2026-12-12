package io.github.sagnikdas53.umbreon.ui

import android.os.Build
import android.os.Bundle
import android.util.SizeF
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import io.github.sagnikdas53.umbreon.data.WidgetEntry
import io.github.sagnikdas53.umbreon.widget.WidgetHostController

/**
 * One hosted widget, filling the cells it spans. It is told its real size every time that
 * changes, so widgets that offer several layouts pick the one that fits.
 */
@Composable
fun HostedWidget(
    widget: WidgetEntry,
    controller: WidgetHostController,
    generation: Int,
    width: Dp,
    height: Dp,
    onRemove: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    // Keyed on the generation as well as the id: a provider that was unavailable when this first
    // ran can come back without either of those changing. See [WidgetHostController.providerGeneration].
    val info = remember(widget.id, generation) { controller.providerInfo(widget.id) }

    if (info == null) {
        // The provider was uninstalled, or its profile is unavailable for now.
        Surface(
            color = MaterialTheme.colorScheme.errorContainer,
            shape = RoundedCornerShape(20.dp),
            modifier = modifier.fillMaxSize(),
        ) {
            Column(
                modifier = Modifier.padding(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "Widget unavailable",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    textAlign = TextAlign.Center,
                )
                TextButton(onClick = { onRemove(widget.id) }) { Text("Remove") }
            }
        }
        return
    }

    val widthDp = width.value.toInt()
    val heightDp = height.value.toInt()
    Box(modifier.fillMaxSize().clip(RoundedCornerShape(20.dp))) {
        AndroidView(
            factory = { context -> controller.host.createView(context, widget.id, info) },
            modifier = Modifier.fillMaxSize(),
            update = { view ->
                if (widthDp > 0 && heightDp > 0) {
                    runCatching {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            view.updateAppWidgetSize(Bundle(), listOf(SizeF(widthDp.toFloat(), heightDp.toFloat())))
                        } else {
                            // A fresh Bundle: updateAppWidgetSize writes the size options into it.
                            @Suppress("DEPRECATION")
                            view.updateAppWidgetSize(Bundle(), widthDp, heightDp, widthDp, heightDp)
                        }
                    }
                }
            },
        )
    }
}
