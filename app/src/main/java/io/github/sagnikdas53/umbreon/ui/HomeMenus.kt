package io.github.sagnikdas53.umbreon.ui

import android.appwidget.AppWidgetProviderInfo
import androidx.compose.foundation.Image
import androidx.core.graphics.drawable.toBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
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
import androidx.compose.material.icons.filled.Edit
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

/** Add and remove home-screen widgets. Moving and resizing happen on home itself. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WidgetManagerSheet(
    widgets: List<WidgetEntry>,
    controller: WidgetHostController,
    onAdd: () -> Unit,
    onRemove: (Int) -> Unit,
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
                        IconButton(onClick = { onRemove(widget.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.remove_widget))
                        }
                    }
                }
            }
        }
    }
}

/** One app's widgets, for the picker. */
private class WidgetGroup(val label: String, val packageName: String, val providers: List<AppWidgetProviderInfo>)

/**
 * Every widget on the device, grouped by the app that provides it, each with its preview and the
 * size it will take on the home grid in cells. [cellWidthDp] and [cellHeightDp] are the grid's
 * current cell size; zero before home has been laid out, when sizes are left out.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WidgetPickerSheet(
    controller: WidgetHostController,
    columns: Int,
    rows: Int,
    cellWidthDp: Float,
    cellHeightDp: Float,
    onPick: (AppWidgetProviderInfo) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val packageManager = context.packageManager

    var groups by remember { mutableStateOf<List<WidgetGroup>?>(null) }
    LaunchedEffect(controller) {
        groups = withContext(Dispatchers.IO) {
            controller.providers()
                .groupBy { it.provider.packageName }
                .map { (pkg, list) ->
                    val appLabel = runCatching {
                        packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkg, 0)).toString()
                    }.getOrDefault(pkg)
                    WidgetGroup(appLabel, pkg, list.sortedBy { it.loadLabel(packageManager).orEmpty().lowercase() })
                }
                .sortedBy { it.label.lowercase() }
        }
    }
    var expanded by remember { mutableStateOf<String?>(null) }

    // Opens full height: the list fills in after the sheet is up, and a half-open sheet measured
    // while empty used to leave the list hidden behind the navigation bar.
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Text(
            text = stringResource(R.string.add_widget),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
        )
        val list = groups
        if (list == null) {
            Spacer(Modifier.height(200.dp))
            return@ModalBottomSheet
        }
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding(),
        ) {
            for (group in list) {
                item(key = "g:" + group.packageName) {
                    WidgetGroupHeader(group, open = expanded == group.packageName) {
                        expanded = if (expanded == group.packageName) null else group.packageName
                    }
                }
                if (expanded == group.packageName) {
                    items(items = group.providers, key = { it.provider.flattenToString() + it.profile.hashCode() }) { provider ->
                        WidgetProviderRow(provider, columns, rows, cellWidthDp, cellHeightDp) {
                            onDismiss()
                            onPick(provider)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun WidgetGroupHeader(group: WidgetGroup, open: Boolean, onClick: () -> Unit) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val iconCache = LocalIconCache.current
    val sizePx = with(density) { 36.dp.toPx().toInt() }
    var icon by remember(group.packageName) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(group.packageName, sizePx) {
        icon = withContext(Dispatchers.IO) {
            runCatching { context.packageManager.getApplicationIcon(group.packageName) }.getOrNull()
                ?.let { iconCache.bitmapOf(it, sizePx) }
        }
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 12.dp),
    ) {
        val bitmap = icon
        if (bitmap != null) Image(bitmap, contentDescription = null, modifier = Modifier.size(36.dp))
        else Spacer(Modifier.size(36.dp))
        Column(Modifier.weight(1f)) {
            Text(group.label, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                text = if (group.providers.size == 1) "1 widget" else "${group.providers.size} widgets",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Icon(
            if (open) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
            contentDescription = null,
        )
    }
}

@Composable
private fun WidgetProviderRow(
    provider: AppWidgetProviderInfo,
    columns: Int,
    rows: Int,
    cellWidthDp: Float,
    cellHeightDp: Float,
    onClick: () -> Unit,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val iconCache = LocalIconCache.current
    val maxPx = with(density) { 220.dp.toPx().toInt() }

    // The provider's own preview picture, else its icon, scaled down off the main thread.
    var preview by remember(provider) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(provider, maxPx) {
        preview = withContext(Dispatchers.IO) {
            val dpi = context.resources.displayMetrics.densityDpi
            val drawable = runCatching { provider.loadPreviewImage(context, dpi) }.getOrNull()
                ?: runCatching { provider.loadIcon(context, dpi) }.getOrNull()
            drawable?.let { d ->
                val w = d.intrinsicWidth.takeIf { it > 0 } ?: maxPx
                val h = d.intrinsicHeight.takeIf { it > 0 } ?: maxPx
                val scale = minOf(1f, maxPx.toFloat() / maxOf(w, h))
                runCatching {
                    d.toBitmap((w * scale).toInt().coerceAtLeast(1), (h * scale).toInt().coerceAtLeast(1)).asImageBitmap()
                }.getOrNull() ?: iconCache.bitmapOf(d, maxPx / 3)
            }
        }
    }

    val label = provider.loadLabel(context.packageManager).orEmpty()
    val description = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
        remember(provider) { runCatching { provider.loadDescription(context)?.toString() }.getOrNull() }
    } else {
        null
    }
    val size = if (cellWidthDp > 0f && cellHeightDp > 0f) {
        val (w, h) = widgetSpan(provider, 0, cellWidthDp, cellHeightDp, columns, rows, density.density)
        "$w \u00d7 $h"
    } else {
        null
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(start = 40.dp, end = 24.dp, top = 8.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        val bitmap = preview
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 72.dp, max = 220.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .padding(8.dp),
        ) {
            if (bitmap != null) Image(bitmap, contentDescription = null)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            if (size != null) {
                Text(size, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            }
        }
        if (!description.isNullOrBlank()) {
            Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Long press on a widget, released without dragging it. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WidgetMenuSheet(
    widget: WidgetEntry,
    controller: WidgetHostController,
    onResize: () -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val label = remember(widget.id) {
        controller.providerInfo(widget.id)?.loadLabel(context.packageManager) ?: "Widget"
    }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState()) {
        Column(Modifier.navigationBarsPadding().padding(bottom = 16.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
            )
            Text(
                text = "Long-press and drag to move it.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 24.dp),
            )
            SheetRow(
                label = "Resize",
                icon = Icons.Default.Edit,
                onClick = {
                    onDismiss()
                    onResize()
                },
            )
            SheetRow(
                label = stringResource(R.string.remove_widget),
                icon = Icons.Default.Delete,
                onClick = {
                    onDismiss()
                    onRemove()
                },
            )
        }
    }
}
