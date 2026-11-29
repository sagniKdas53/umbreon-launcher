package io.github.sagnikdas53.umbreon.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.sagnikdas53.umbreon.data.AppEntry
import io.github.sagnikdas53.umbreon.data.DockItem
import io.github.sagnikdas53.umbreon.data.Folder
import io.github.sagnikdas53.umbreon.data.FolderShape
import io.github.sagnikdas53.umbreon.data.IconSpec
import android.graphics.Rect as AndroidRect

private fun FolderShape.toShape(): Shape = when (this) {
    FolderShape.CIRCLE -> CircleShape
    FolderShape.SQUIRCLE -> RoundedCornerShape(28)
    FolderShape.SQUARE -> RoundedCornerShape(8)
}

/** A dock slot showing up to four of a folder's apps in a 2x2 preview. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun FolderTile(
    folder: DockItem.Group,
    spec: IconSpec,
    iconSizeDp: Int,
    shape: FolderShape,
    showLabel: Boolean,
    labelColor: Color,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val mini = (iconSizeDp * 0.38f).dp
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = modifier
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(vertical = 6.dp, horizontal = 2.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(iconSizeDp.dp)
                .clip(shape.toShape())
                .background(Color.White.copy(alpha = 0.28f)),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                for (row in folder.apps.take(4).chunked(2)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        for (entry in row) AppIcon(entry, spec, Modifier.size(mini))
                        if (row.size == 1) Box(Modifier.size(mini))
                    }
                }
            }
        }
        if (showLabel) {
            Text(
                text = folder.name,
                style = MaterialTheme.typography.labelMedium,
                color = labelColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/** An open folder: its apps in a grid. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FolderSheet(
    folder: DockItem.Group,
    spec: IconSpec,
    iconSizeDp: Int,
    showLabels: Boolean,
    onAppClick: (AppEntry, AndroidRect) -> Unit,
    onAppLongClick: (AppEntry, AndroidRect) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState()) {
        Column(Modifier.navigationBarsPadding().padding(bottom = 16.dp)) {
            Text(
                folder.name,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
            )
            if (folder.apps.isEmpty()) {
                Text(
                    "Empty. Long-press an app and choose \"Add to a dock folder\".",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(24.dp),
                )
            }
            LazyVerticalGrid(columns = GridCells.Fixed(4), modifier = Modifier.padding(horizontal = 12.dp)) {
                items(folder.apps, key = { it.key.serialize() }) { entry ->
                    AppTile(
                        entry = entry,
                        spec = spec,
                        iconSizeDp = iconSizeDp,
                        showLabel = showLabels,
                        onClick = { bounds -> onDismiss(); onAppClick(entry, bounds) },
                        onLongClick = { bounds -> onAppLongClick(entry, bounds) },
                        labelColor = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}

/** Rename a folder, or take it off the dock. */
@Composable
internal fun FolderMenuDialog(
    folder: DockItem.Group,
    onRename: (String) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember(folder.folderId) { mutableStateOf(folder.name) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Folder") },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(40) },
                    singleLine = true,
                    label = { Text("Name") },
                    modifier = Modifier.fillMaxWidth(),
                )
                TextButton(onClick = { onDelete(); onDismiss() }) {
                    Text("Remove folder from the dock", color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = { TextButton(onClick = { onRename(name); onDismiss() }) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

/** Pick which dock folder an app goes into, or start a new one. */
@Composable
internal fun AddToFolderDialog(
    folders: Map<String, Folder>,
    dockFull: Boolean,
    onPick: (folderId: String?, newName: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var newName by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add to a dock folder") },
        text = {
            Column {
                for ((id, folder) in folders) {
                    Text(
                        folder.name,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onPick(id, folder.name); onDismiss() }
                            .padding(vertical = 10.dp),
                    )
                }
                if (dockFull) {
                    Text(
                        "The dock is full, so a new folder needs a free slot first.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                } else {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it.take(40) },
                        singleLine = true,
                        label = { Text("New folder name") },
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    )
                }
            }
        },
        confirmButton = {
            if (!dockFull) {
                TextButton(onClick = { onPick(null, newName.ifBlank { "Folder" }); onDismiss() }) { Text("Create") }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
