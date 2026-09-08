package io.github.sagnikdas53.umbreon.ui

import android.os.Bundle
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.sagnikdas53.umbreon.data.WidgetEntry
import io.github.sagnikdas53.umbreon.widget.WidgetHostController

/** The stack of widgets on the home screen, in the order the user arranged them. */
@Composable
fun WidgetStack(
    widgets: List<WidgetEntry>,
    controller: WidgetHostController,
    onRemove: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (widgets.isEmpty()) return
    val generation by controller.providerGeneration.collectAsStateWithLifecycle()
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        for (widget in widgets) {
            key(widget.id) {
                HostedWidget(widget, controller, generation, onRemove)
            }
        }
    }
}

@Composable
private fun HostedWidget(
    widget: WidgetEntry,
    controller: WidgetHostController,
    generation: Int,
    onRemove: (Int) -> Unit,
) {
    // Keyed on the generation as well as the id: a provider that was unavailable when this first
    // ran can come back without either of those changing. See [WidgetHostController.providerGeneration].
    val info = remember(widget.id, generation) { controller.providerInfo(widget.id) }
    val density = LocalDensity.current
    var widthDp by remember { mutableIntStateOf(0) }

    if (info == null) {
        // The provider was uninstalled, or its profile is unavailable for now.
        Surface(
            color = MaterialTheme.colorScheme.errorContainer,
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "This widget is no longer available",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                )
                TextButton(onClick = { onRemove(widget.id) }) { Text("Remove") }
            }
        }
        return
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(widget.heightDp.dp)
            .clip(RoundedCornerShape(20.dp))
            .onSizeChanged { size ->
                widthDp = with(density) { size.width.toDp().value.toInt() }
            },
    ) {
        AndroidView(
            factory = { context ->
                controller.host.createView(context, widget.id, info)
            },
            modifier = Modifier.fillMaxWidth().height(widget.heightDp.dp),
            update = { view ->
                if (widthDp > 0) {
                    // Widgets pick a layout from the size they are told they have.
                    runCatching {
                        // A fresh Bundle: updateAppWidgetSize writes the size options into it.
                        view.updateAppWidgetSize(
                            Bundle(),
                            widthDp,
                            widget.heightDp,
                            widthDp,
                            widget.heightDp,
                        )
                    }
                }
            },
        )
    }
}
