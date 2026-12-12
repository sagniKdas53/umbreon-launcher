package io.github.sagnikdas53.umbreon.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * The prominent disclosure Google Play requires before an app sends the person to Accessibility
 * settings: what the service does, what it does not do, and an explicit choice. Umbreon only opens
 * Accessibility settings after "Agree and continue".
 */
@Composable
fun AccessibilityDisclosureDialog(onAgree: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Turn on Umbreon gestures?") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    "Umbreon uses Android's Accessibility service API for one thing: to carry out " +
                        "the system actions you assign to home-screen gestures. Those are locking the " +
                        "screen, opening notifications or quick settings, and showing recent apps.",
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    "The service cannot read what is on your screen, receives no events, and " +
                        "collects no data. Umbreon has no internet access, so nothing is sent anywhere.",
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    "On the next screen, choose \"Umbreon gestures\" and turn it on. You can turn it " +
                        "off there at any time.",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        },
        confirmButton = { TextButton(onClick = onAgree) { Text("Agree and continue") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("No thanks") } },
    )
}
