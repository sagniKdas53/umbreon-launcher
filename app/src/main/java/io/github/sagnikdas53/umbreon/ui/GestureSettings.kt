package io.github.sagnikdas53.umbreon.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import io.github.sagnikdas53.umbreon.data.AppEntry
import io.github.sagnikdas53.umbreon.data.AppKey
import io.github.sagnikdas53.umbreon.data.GestureAction
import io.github.sagnikdas53.umbreon.data.GestureBinding
import io.github.sagnikdas53.umbreon.data.GestureType
import io.github.sagnikdas53.umbreon.data.IconSpec
import io.github.sagnikdas53.umbreon.data.UmbreonSettings
import io.github.sagnikdas53.umbreon.system.UmbreonAccessibilityService

/** Settings page listing every home-screen gesture and what it does. */
@Composable
internal fun GestureSettingsPage(
    settings: UmbreonSettings,
    apps: List<AppEntry>,
    iconSpec: IconSpec,
    onChange: (GestureType, GestureBinding) -> Unit,
) {
    val context = LocalContext.current
    var editing by remember { mutableStateOf<GestureType?>(null) }
    var pickingAppFor by remember { mutableStateOf<GestureType?>(null) }

    // Re-checked whenever the person comes back from system settings.
    var serviceCheck by remember { mutableIntStateOf(0) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) serviceCheck++
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    val serviceOn = remember(serviceCheck) { UmbreonAccessibilityService.isEnabled(context) }
    val needsService = settings.gestures.values.any { it.action.needsAccessibility }
    var showDisclosure by remember { mutableStateOf(false) }
    if (showDisclosure) {
        AccessibilityDisclosureDialog(
            onAgree = { showDisclosure = false; UmbreonAccessibilityService.openSettings(context) },
            onDismiss = { showDisclosure = false },
        )
    }

    LazyColumn(Modifier.fillMaxSize().navigationBarsPadding()) {
        item {
            NavigationRow(
                title = "Gesture service: " + if (serviceOn) "on" else "off",
                subtitle = if (serviceOn) {
                    "Lock, notifications, quick settings and recents work. It reads nothing on screen."
                } else if (needsService) {
                    "Some gestures below need it. Tap to turn on \"Umbreon gestures\" in Accessibility."
                } else {
                    "Only needed for lock, notifications, quick settings and recents."
                },
                // Turning it on goes through the disclosure; turning it off does not need it.
                onClick = {
                    if (serviceOn) UmbreonAccessibilityService.openSettings(context) else showDisclosure = true
                },
            )
        }
        item { SectionHeader("Gestures") }
        items(GestureType.entries.toList()) { type ->
            val binding = settings.gesture(type)
            NavigationRow(
                title = type.title,
                subtitle = describe(binding, apps),
                onClick = { editing = type },
            )
        }
    }

    editing?.let { type ->
        val current = settings.gesture(type)
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text(type.title) },
            confirmButton = { TextButton(onClick = { editing = null }) { Text("Close") } },
            text = {
                LazyColumn {
                    items(GestureAction.entries.toList()) { action ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .selectable(
                                    selected = action == current.action,
                                    onClick = {
                                        editing = null
                                        if (action == GestureAction.LAUNCH_APP) {
                                            pickingAppFor = type
                                        } else {
                                            onChange(type, GestureBinding(action))
                                        }
                                    },
                                )
                                .padding(vertical = 10.dp),
                        ) {
                            RadioButton(selected = action == current.action, onClick = null)
                            Text(
                                text = action.title,
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.padding(start = 16.dp),
                            )
                        }
                    }
                }
            },
        )
    }

    pickingAppFor?.let { type ->
        AlertDialog(
            onDismissRequest = { pickingAppFor = null },
            title = { Text("Open which app?") },
            confirmButton = { TextButton(onClick = { pickingAppFor = null }) { Text("Cancel") } },
            text = {
                LazyColumn(Modifier.heightIn(max = 420.dp)) {
                    items(apps, key = { it.key.serialize() }) { entry ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    pickingAppFor = null
                                    onChange(type, GestureBinding(GestureAction.LAUNCH_APP, entry.key.serialize()))
                                }
                                .padding(vertical = 8.dp),
                        ) {
                            AppIcon(entry, iconSpec, Modifier.size(36.dp))
                            Text(entry.label, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            },
        )
    }
}

private fun describe(binding: GestureBinding, apps: List<AppEntry>): String {
    if (binding.action != GestureAction.LAUNCH_APP) return binding.action.title
    val key = binding.app?.let(AppKey::deserialize)
    val label = apps.firstOrNull { it.key == key }?.label ?: "an app that is not installed"
    return "Open $label"
}
