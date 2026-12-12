package io.github.sagnikdas53.umbreon.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import io.github.sagnikdas53.umbreon.UmbreonApp
import io.github.sagnikdas53.umbreon.data.AppEntry
import io.github.sagnikdas53.umbreon.data.IconPackInfo
import io.github.sagnikdas53.umbreon.data.IconPacks
import io.github.sagnikdas53.umbreon.data.CustomIcons
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import io.github.sagnikdas53.umbreon.data.IconSpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Rename an app and pick its icon from any installed icon pack. Both changes are staged and saved
 * together, so choosing an icon never throws away a name being typed.
 */
@Composable
internal fun CustomizeAppDialog(
    entry: AppEntry,
    iconSpec: IconSpec,
    onRename: (String?) -> Unit,
    onIcon: (String?) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val packs = (context.applicationContext as UmbreonApp).iconPacks
    var name by remember(entry.key) { mutableStateOf(entry.label) }
    var icon by remember(entry.key) { mutableStateOf(entry.iconOverride) }
    var choosingFrom by remember { mutableStateOf<IconPackInfo?>(null) }
    val installed by produceState(initialValue = emptyList<IconPackInfo>()) {
        value = withContext(Dispatchers.IO) { packs.installed() }
    }

    val scope = rememberCoroutineScope()
    // The system photo picker: no storage permission, and Umbreon only sees the one picture chosen.
    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val saved = withContext(Dispatchers.IO) { CustomIcons.save(context, uri) }
            if (saved != null) icon = saved
            else Toast.makeText(context, "Could not read that picture", Toast.LENGTH_SHORT).show()
        }
    }

    val pack = choosingFrom
    if (pack != null) {
        IconPicker(pack = pack, onPick = { picked -> icon = picked; choosingFrom = null }, onBack = { choosingFrom = null })
        return
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Customise") },
        confirmButton = {
            TextButton(
                onClick = {
                    onRename(name)
                    if (icon != entry.iconOverride) onIcon(icon)
                    onDismiss()
                },
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    IconPreview(entry, iconSpec, icon)
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it.take(60) },
                        singleLine = true,
                        label = { Text("Name") },
                        modifier = Modifier.weight(1f),
                    )
                }
                if (entry.label != entry.originalLabel) {
                    TextButton(onClick = { name = entry.originalLabel }) {
                        Text("Use the original name, ${entry.originalLabel}")
                    }
                }
                Text("Icon", style = MaterialTheme.typography.titleSmall)
                if (icon != null) {
                    TextButton(onClick = { icon = null }) { Text("Use the default icon") }
                }
                Text(
                    text = "Choose a picture",
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }
                        .padding(vertical = 10.dp),
                )
                if (installed.isEmpty()) {
                    Text(
                        "Install an icon pack to choose icons from it too.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    LazyColumn(Modifier.heightIn(max = 200.dp)) {
                        items(installed, key = { it.packageName }) { info ->
                            Text(
                                text = "Choose from ${info.label}",
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { choosingFrom = info }
                                    .padding(vertical = 10.dp),
                            )
                        }
                    }
                }
            }
        },
    )
}

/** The icon as it will look once saved: the staged pack icon, or the app's own. */
@Composable
private fun IconPreview(entry: AppEntry, iconSpec: IconSpec, staged: String?) {
    val app = LocalContext.current.applicationContext as UmbreonApp
    val sizePx = with(LocalDensity.current) { 48.dp.toPx().toInt() }
    if (staged == entry.iconOverride) {
        AppIcon(entry, iconSpec, Modifier.size(48.dp))
        return
    }
    if (staged == null) {
        AppIcon(entry.withOverrides(entry.label, null), iconSpec, Modifier.size(48.dp))
        return
    }
    var bitmap by remember(staged) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(staged) {
        bitmap = if (CustomIcons.isCustom(staged)) app.icons.loadCustomIcon(staged, sizePx)
        else IconPacks.splitOverride(staged)?.let { (pack, name) -> app.icons.loadPackIcon(pack, name, sizePx) }
    }
    Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
        bitmap?.let { Image(it, contentDescription = null, modifier = Modifier.size(48.dp)) }
    }
}

@Composable
private fun IconPicker(pack: IconPackInfo, onPick: (String) -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    val app = context.applicationContext as UmbreonApp
    var filter by remember { mutableStateOf("") }
    var names by remember(pack.packageName) { mutableStateOf(emptyList<String>()) }
    LaunchedEffect(pack.packageName) {
        names = withContext(Dispatchers.IO) { app.iconPacks.iconNames(pack.packageName) }
    }
    val shown = remember(names, filter) {
        val needle = filter.trim().lowercase().replace(' ', '_')
        if (needle.isEmpty()) names else names.filter { needle in it.lowercase() }
    }
    val sizePx = with(LocalDensity.current) { 44.dp.toPx().toInt() }

    AlertDialog(
        onDismissRequest = onBack,
        title = { Text(pack.label) },
        confirmButton = { TextButton(onClick = onBack) { Text("Back") } },
        text = {
            Column {
                OutlinedTextField(
                    value = filter,
                    onValueChange = { filter = it },
                    singleLine = true,
                    label = { Text("Search icons") },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                if (names.isEmpty()) {
                    Text("Loading…", style = MaterialTheme.typography.bodySmall)
                }
                LazyVerticalGrid(columns = GridCells.Adaptive(56.dp), modifier = Modifier.heightIn(max = 360.dp)) {
                    items(shown, key = { it }) { name ->
                        var bitmap by remember(name) { mutableStateOf<ImageBitmap?>(null) }
                        LaunchedEffect(name) { bitmap = app.icons.loadPackIcon(pack.packageName, name, sizePx) }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(56.dp)
                                .clickable { onPick("${pack.packageName}/$name") },
                        ) {
                            bitmap?.let { Image(it, contentDescription = name, modifier = Modifier.size(44.dp)) }
                        }
                    }
                }
            }
        },
    )
}
