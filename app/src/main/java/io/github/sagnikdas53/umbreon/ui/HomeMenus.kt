package io.github.sagnikdas53.umbreon.ui

import android.appwidget.AppWidgetProviderInfo
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.sagnikdas53.umbreon.R
import io.github.sagnikdas53.umbreon.data.LauncherActions
import io.github.sagnikdas53.umbreon.data.WidgetEntry
import io.github.sagnikdas53.umbreon.widget.WidgetHostController
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Long-press on empty home space. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeMenuSheet(
    layoutLocked: Boolean = false,
    onDismiss: () -> Unit,
    onManageWidgets: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val context = LocalContext.current
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState()) {
        Column(Modifier.navigationBarsPadding().padding(bottom = 16.dp)) {
            if (!layoutLocked) {
                SheetRow(
                    label = stringResource(R.string.widgets),
                    icon = Icons.Default.Add,
                    onClick = {
                        onDismiss()
                        onManageWidgets()
                    },
                )
            }
            SheetRow(
                label = stringResource(R.string.wallpaper),
                icon = UmbreonIcons.Wallpaper,
                onClick = {
                    LauncherActions.openWallpaperPicker(context)
                    onDismiss()
                },
            )
            SheetRow(
                label = stringResource(R.string.settings),
                icon = Icons.Default.Settings,
                onClick = {
                    onDismiss()
                    onOpenSettings()
                },
            )
        }
    }
}

/** Add, reorder, resize and remove home-screen widgets. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WidgetManagerSheet(
    widgets: List<WidgetEntry>,
    controller: WidgetHostController,
    onAdd: () -> Unit,
    onRemove: (Int) -> Unit,
    onResize: (Int, Int) -> Unit,
    onMove: (Int, Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val generation by controller.providerGeneration.collectAsStateWithLifecycle()
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState()) {
        Column(Modifier.navigationBarsPadding().padding(bottom = 16.dp)) {
            SheetRow(
                label = stringResource(R.string.add_widget),
                icon = Icons.Default.Add,
                onClick = {
                    onDismiss()
                    onAdd()
                },
            )

            if (widgets.isNotEmpty()) HorizontalDivider(Modifier.padding(vertical = 8.dp))

            for (widget in widgets) {
                val info = remember(widget.id, generation) { controller.providerInfo(widget.id) }
                val label = info?.loadLabel(LocalContext.current.packageManager) ?: "Unavailable widget"

                Column(Modifier.padding(horizontal = 24.dp, vertical = 8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(onClick = { onMove(widget.id, -1) }) {
                            Icon(Icons.Default.KeyboardArrowUp, contentDescription = "Move up")
                        }
                        IconButton(onClick = { onMove(widget.id, 1) }) {
                            Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Move down")
                        }
                        IconButton(onClick = { onRemove(widget.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.remove_widget))
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Slider(
                            value = widget.heightDp.toFloat(),
                            onValueChange = { onResize(widget.id, it.toInt()) },
                            valueRange = WidgetEntry.MIN_HEIGHT_DP.toFloat()..WidgetEntry.MAX_HEIGHT_DP.toFloat(),
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(Modifier.size(12.dp))
                        Text("${widget.heightDp} dp", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

/** The list of every widget provider installed on the device. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WidgetPickerSheet(
    controller: WidgetHostController,
    onPick: (AppWidgetProviderInfo) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val packageManager = context.packageManager

    var providers by remember { mutableStateOf(emptyList<AppWidgetProviderInfo>()) }
    LaunchedEffect(controller) {
        providers = withContext(Dispatchers.IO) {
            controller.providers().sortedBy { it.loadLabel(packageManager).orEmpty().lowercase() }
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState()) {
        Text(
            text = stringResource(R.string.add_widget),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
        )
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 520.dp)
                .navigationBarsPadding(),
        ) {
            items(items = providers, key = { it.provider.flattenToString() + it.profile.hashCode() }) { provider ->
                WidgetProviderRow(provider) {
                    onDismiss()
                    onPick(provider)
                }
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun WidgetProviderRow(provider: AppWidgetProviderInfo, onClick: () -> Unit) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val iconCache = LocalIconCache.current
    val sizePx = with(density) { 32.dp.toPx().toInt() }

    var icon by remember(provider) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(provider, sizePx) {
        icon = withContext(Dispatchers.IO) {
            val drawable = runCatching {
                provider.loadIcon(context, context.resources.displayMetrics.densityDpi)
            }.getOrNull()
            drawable?.let { iconCache.bitmapOf(it, sizePx) }
        }
    }

    val label = provider.loadLabel(context.packageManager).orEmpty()
    val size = "${provider.minWidth}\u00d7${provider.minHeight} px minimum"

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(20.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 10.dp),
    ) {
        val bitmap = icon
        if (bitmap != null) {
            Image(bitmap = bitmap, contentDescription = null, modifier = Modifier.size(32.dp))
        } else {
            Spacer(Modifier.size(32.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                text = size,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
    HorizontalDivider()
}
