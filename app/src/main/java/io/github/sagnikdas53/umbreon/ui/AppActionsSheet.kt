package io.github.sagnikdas53.umbreon.ui

import android.content.pm.ShortcutInfo
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.sagnikdas53.umbreon.R
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.IconButton
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.sagnikdas53.umbreon.system.BadgeListener
import io.github.sagnikdas53.umbreon.system.Badges
import io.github.sagnikdas53.umbreon.data.AppEntry
import io.github.sagnikdas53.umbreon.data.IconSpec
import io.github.sagnikdas53.umbreon.data.LauncherActions
import io.github.sagnikdas53.umbreon.data.HideLevel
import io.github.sagnikdas53.umbreon.data.UmbreonSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import android.graphics.Rect as AndroidRect

/** Long-press menu for a single app: its shortcuts first, then the actions people actually use. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppActionsSheet(
    entry: AppEntry,
    bounds: AndroidRect?,
    settings: UmbreonSettings,
    iconSpec: IconSpec,
    onDismiss: () -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleHome: () -> Unit = {},
    onSetHidden: (HideLevel) -> Unit,
    onCustomize: () -> Unit = {},
    onAddToFolder: () -> Unit = {},
    onRemoveFromFolder: () -> Unit = {},
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val sheetState = rememberModalBottomSheetState()
    val iconCache = LocalIconCache.current

    var shortcuts by remember(entry.key) { mutableStateOf<List<ShortcutInfo>>(emptyList()) }
    LaunchedEffect(entry.key) {
        shortcuts = withContext(Dispatchers.IO) { LauncherActions.shortcuts(context, entry) }
    }

    val notifications by Badges.state.collectAsStateWithLifecycle()
    val previews = if (settings.badges) {
        notifications["${entry.key.packageName}/${entry.key.userSerial}"]?.previews.orEmpty()
    } else {
        emptyList()
    }

    val isFavorite = settings.isFavorite(entry.key)
    val isHidden = settings.isHidden(entry.key)
    val hiddenFromSearch = settings.isHiddenFromSearch(entry.key)

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        // Scrolls, so notification previews and shortcuts can never push App info and
        // Uninstall off the bottom of the screen.
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(bottom = 12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 8.dp),
            ) {
                AppIcon(entry, iconSpec, Modifier.size(44.dp))
                Column {
                    Text(
                        text = entry.label,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (entry.isWork) {
                            "${entry.packageName} · ${stringResource(R.string.work_badge)}"
                        } else {
                            entry.packageName
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (previews.isNotEmpty()) {
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                for (preview in previews) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().padding(start = 24.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                preview.title,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (preview.text.isNotBlank()) {
                                Text(
                                    preview.text,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        IconButton(onClick = { BadgeListener.dismiss(preview.key) }) {
                            Icon(Icons.Default.Close, contentDescription = "Dismiss")
                        }
                    }
                }
            }

            if (shortcuts.isNotEmpty()) {
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                for (shortcut in shortcuts.take(6)) {
                    val sizePx = with(density) { 24.dp.toPx().toInt() }
                    var icon by remember(shortcut.id) { mutableStateOf<ImageBitmap?>(null) }
                    LaunchedEffect(shortcut.id) { icon = iconCache.loadShortcut(shortcut, sizePx) }

                    SheetRow(
                        label = LauncherActions.shortcutLabel(shortcut),
                        onClick = {
                            LauncherActions.startShortcut(context, shortcut, bounds)
                            onDismiss()
                        },
                        leading = {
                            val bitmap = icon
                            if (bitmap != null) {
                                Image(bitmap = bitmap, contentDescription = null, modifier = Modifier.size(24.dp))
                            } else {
                                Spacer(Modifier.size(24.dp))
                            }
                        },
                    )
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

            val folderId = settings.folderOf(entry.key)
            if (!settings.lockLayout && !entry.isPrivate && !isHidden) {
                val onHome = settings.homeApps.any { it.key == entry.key.serialize() }
                SheetRow(
                    label = if (onHome) "Remove from home" else "Add to home",
                    icon = if (onHome) Icons.Default.Close else Icons.Default.Home,
                    onClick = {
                        onToggleHome()
                        onDismiss()
                    },
                )
            }
            if (!settings.lockLayout) {
                SheetRow(
                    label = stringResource(if (isFavorite) R.string.unpin_from_dock else R.string.pin_to_dock),
                    icon = Icons.Default.Star,
                    onClick = {
                        onToggleFavorite()
                        onDismiss()
                    },
                )
                if (folderId != null) {
                    SheetRow(
                        label = "Remove from ${settings.folders[folderId]?.name ?: "folder"}",
                        icon = Icons.Default.Close,
                        onClick = {
                            onRemoveFromFolder()
                            onDismiss()
                        },
                    )
                } else {
                    SheetRow(
                        label = "Add to a dock folder",
                        icon = Icons.Default.Add,
                        onClick = {
                            onAddToFolder()
                            onDismiss()
                        },
                    )
                }
            }
            // Two levels: out of the drawer but still found by name (say, a terminal), or out of
            // search too (say, a banking app), which is what the lock protects.
            fun hide(level: HideLevel) {
                onSetHidden(level)
                onDismiss()
            }
            if (!isHidden) {
                SheetRow(label = stringResource(R.string.hide_app), icon = Icons.Default.Close, onClick = { hide(HideLevel.DRAWER) })
                SheetRow(label = "Hide from drawer and search", icon = Icons.Default.Lock, onClick = { hide(HideLevel.EVERYWHERE) })
            } else {
                SheetRow(label = stringResource(R.string.unhide_app), icon = Icons.Default.Check, onClick = { hide(HideLevel.NONE) })
                if (hiddenFromSearch) {
                    SheetRow(label = "Let search find it", icon = Icons.Default.Search, onClick = { hide(HideLevel.DRAWER) })
                } else {
                    SheetRow(label = "Hide from search too", icon = Icons.Default.Lock, onClick = { hide(HideLevel.EVERYWHERE) })
                }
            }
            SheetRow(
                label = "Change name or icon",
                icon = Icons.Default.Edit,
                onClick = {
                    onCustomize()
                    onDismiss()
                },
            )
            SheetRow(
                label = stringResource(R.string.app_info),
                icon = Icons.Default.Info,
                onClick = {
                    LauncherActions.openAppInfo(context, entry, bounds)
                    onDismiss()
                },
            )
            if (LauncherActions.isUninstallable(entry)) {
                SheetRow(
                    label = stringResource(R.string.uninstall),
                    icon = Icons.Default.Delete,
                    onClick = {
                        LauncherActions.uninstall(context, entry)
                        onDismiss()
                    },
                )
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
internal fun SheetRow(
    label: String,
    onClick: () -> Unit,
    icon: ImageVector? = null,
    leading: (@Composable () -> Unit)? = null,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(20.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 14.dp),
    ) {
        when {
            leading != null -> leading()
            icon != null -> Icon(icon, contentDescription = null, modifier = Modifier.size(24.dp))
            else -> Spacer(Modifier.size(24.dp))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
