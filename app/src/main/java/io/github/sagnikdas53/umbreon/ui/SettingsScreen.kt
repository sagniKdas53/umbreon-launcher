package io.github.sagnikdas53.umbreon.ui

import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import io.github.sagnikdas53.umbreon.data.AppEntry
import io.github.sagnikdas53.umbreon.data.ClockFormat
import io.github.sagnikdas53.umbreon.data.IconShape
import io.github.sagnikdas53.umbreon.data.LauncherActions
import io.github.sagnikdas53.umbreon.data.ThemeMode
import io.github.sagnikdas53.umbreon.data.UmbreonSettings

enum class SettingsPage { Root, HiddenApps, About }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: LauncherViewModel,
    settings: UmbreonSettings,
    hiddenApps: List<AppEntry>,
    onManageWidgets: () -> Unit,
    onClose: () -> Unit,
) {
    var page by remember { mutableStateOf(SettingsPage.Root) }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            TopAppBar(
                title = {
                    Text(
                        when (page) {
                            SettingsPage.Root -> "Umbreon settings"
                            SettingsPage.HiddenApps -> "Hidden apps"
                            SettingsPage.About -> "About"
                        }
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            if (page == SettingsPage.Root) onClose() else page = SettingsPage.Root
                        }
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
            )

            when (page) {
                SettingsPage.Root -> SettingsList(
                    viewModel = viewModel,
                    settings = settings,
                    hiddenCount = hiddenApps.size,
                    onManageWidgets = onManageWidgets,
                    onOpenHidden = { page = SettingsPage.HiddenApps },
                    onOpenAbout = { page = SettingsPage.About },
                )

                SettingsPage.HiddenApps -> HiddenAppsList(
                    hiddenApps = hiddenApps,
                    onUnhide = viewModel::toggleHidden,
                )

                SettingsPage.About -> AboutPage()
            }
        }
    }

    // Back inside settings goes up one level before leaving the screen entirely.
    BackHandler {
        if (page == SettingsPage.Root) onClose() else page = SettingsPage.Root
    }
}

/** The version string, read from the installed package so no BuildConfig class is needed. */
@Composable
private fun rememberVersionName(): String {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull().orEmpty()
    }
}

@Composable
private fun SettingsList(
    viewModel: LauncherViewModel,
    settings: UmbreonSettings,
    hiddenCount: Int,
    onManageWidgets: () -> Unit,
    onOpenHidden: () -> Unit,
    onOpenAbout: () -> Unit,
) {
    val context = LocalContext.current
    val version = rememberVersionName()

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val ok = runCatching {
            // A provider that hands back no stream has written nothing. Letting the safe call
            // swallow that would report a backup the user does not actually have.
            val stream = checkNotNull(context.contentResolver.openOutputStream(uri))
            stream.use { it.write(viewModel.settingsRepository.exportJson().toByteArray()) }
        }.isSuccess
        Toast.makeText(context, if (ok) "Settings exported" else "Export failed", Toast.LENGTH_SHORT).show()
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val text = runCatching {
            context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
        }.getOrNull()
        val ok = text != null && viewModel.settingsRepository.importJson(text)
        Toast.makeText(context, if (ok) "Settings restored" else "Could not read that file", Toast.LENGTH_SHORT).show()
    }

    LazyColumn(modifier = Modifier.fillMaxSize().navigationBarsPadding()) {
        item { SectionHeader("Look") }
        item {
            ChoiceRow(
                title = "Theme",
                options = ThemeMode.entries,
                selected = settings.themeMode,
                labelOf = { mode ->
                    when (mode) {
                        ThemeMode.SYSTEM -> "Follow system"
                        ThemeMode.LIGHT -> "Light"
                        ThemeMode.DARK -> "Dark"
                        ThemeMode.BLACK -> "Black (OLED)"
                    }
                },
                onSelect = { mode -> viewModel.update { it.copy(themeMode = mode) } },
            )
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            item {
                SwitchRow(
                    title = "Material You colours",
                    subtitle = "Take the palette from your wallpaper",
                    checked = settings.dynamicColor,
                    onCheckedChange = { value -> viewModel.update { it.copy(dynamicColor = value) } },
                )
            }
        }

        item { SectionHeader("Icons") }
        item {
            ChoiceRow(
                title = "Icon shape",
                options = IconShape.entries,
                selected = settings.iconShape,
                labelOf = { shape ->
                    when (shape) {
                        IconShape.SYSTEM -> "System default"
                        IconShape.CIRCLE -> "Circle"
                        IconShape.ROUNDED -> "Rounded square"
                        IconShape.SQUARE -> "Square"
                    }
                },
                onSelect = { shape -> viewModel.update { it.copy(iconShape = shape) } },
            )
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            item {
                SwitchRow(
                    title = "Themed icons",
                    subtitle = "Use each app's monochrome icon where it has one",
                    checked = settings.themedIcons,
                    onCheckedChange = { value -> viewModel.update { it.copy(themedIcons = value) } },
                )
            }
        }
        item {
            StepperRow(
                title = "Icon size",
                value = settings.iconSizeDp,
                range = 36..76,
                onValueChange = { value -> viewModel.update { it.copy(iconSizeDp = value) } },
                format = { "$it dp" },
            )
        }

        item { SectionHeader("Home screen") }
        item {
            SwitchRow(
                title = "Clock",
                checked = settings.showClock,
                onCheckedChange = { value -> viewModel.update { it.copy(showClock = value) } },
            )
        }
        item {
            SwitchRow(
                title = "Date",
                checked = settings.showDate,
                onCheckedChange = { value -> viewModel.update { it.copy(showDate = value) } },
            )
        }
        item {
            ChoiceRow(
                title = "Clock format",
                options = ClockFormat.entries,
                selected = settings.clockFormat,
                labelOf = { format ->
                    when (format) {
                        ClockFormat.SYSTEM -> "Follow system"
                        ClockFormat.H12 -> "12 hour"
                        ClockFormat.H24 -> "24 hour"
                    }
                },
                onSelect = { format -> viewModel.update { it.copy(clockFormat = format) } },
            )
        }
        item {
            SwitchRow(
                title = "Dock",
                subtitle = "A row of favourites along the bottom",
                checked = settings.showDock,
                onCheckedChange = { value -> viewModel.update { it.copy(showDock = value) } },
            )
        }
        item {
            StepperRow(
                title = "Dock size",
                value = settings.dockColumns,
                range = 3..6,
                onValueChange = { value -> viewModel.update { it.copy(dockColumns = value) } },
                format = { "$it apps" },
            )
        }
        item {
            SwitchRow(
                title = "Dock labels",
                checked = settings.showDockLabels,
                onCheckedChange = { value -> viewModel.update { it.copy(showDockLabels = value) } },
            )
        }
        item {
            NavigationRow(
                title = "Widgets",
                subtitle = if (settings.widgets.isEmpty()) {
                    "None yet"
                } else {
                    "${settings.widgets.size} on the home screen"
                },
                onClick = onManageWidgets,
            )
        }

        item { SectionHeader("App drawer") }
        item {
            StepperRow(
                title = "Columns",
                value = settings.drawerColumns,
                range = 3..6,
                onValueChange = { value -> viewModel.update { it.copy(drawerColumns = value) } },
            )
        }
        item {
            SwitchRow(
                title = "Show names",
                checked = settings.showDrawerLabels,
                onCheckedChange = { value -> viewModel.update { it.copy(showDrawerLabels = value) } },
            )
        }
        item {
            StepperRow(
                title = "Background opacity",
                value = settings.drawerScrimAlpha,
                range = 40..100,
                onValueChange = { value -> viewModel.update { it.copy(drawerScrimAlpha = value) } },
                format = { "$it%" },
            )
        }
        item {
            SwitchRow(
                title = "Open the keyboard with the drawer",
                subtitle = "Start typing as soon as you swipe up",
                checked = settings.openKeyboardInDrawer,
                onCheckedChange = { value -> viewModel.update { it.copy(openKeyboardInDrawer = value) } },
            )
        }
        item {
            NavigationRow(
                title = "Hidden apps",
                subtitle = if (hiddenCount == 0) "None" else "$hiddenCount hidden",
                onClick = onOpenHidden,
            )
        }

        item { SectionHeader("System") }
        item {
            NavigationRow(
                title = "Default launcher",
                subtitle = "Choose which app opens when you press home",
                onClick = { LauncherActions.openHomeSettings(context) },
            )
        }
        item {
            NavigationRow(
                title = "Wallpaper",
                onClick = { LauncherActions.openWallpaperPicker(context) },
            )
        }
        item {
            NavigationRow(
                title = "Back up settings",
                subtitle = "Write a JSON file you can restore later",
                onClick = { exportLauncher.launch("umbreon-settings.json") },
            )
        }
        item {
            NavigationRow(
                title = "Restore settings",
                onClick = { importLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
            )
        }
        item {
            NavigationRow(
                title = "About Umbreon",
                subtitle = "Version $version",
                onClick = onOpenAbout,
            )
        }
        item { Spacer(Modifier.height(32.dp)) }
    }
}

@Composable
private fun HiddenAppsList(
    hiddenApps: List<AppEntry>,
    onUnhide: (AppEntry) -> Unit,
) {
    if (hiddenApps.isEmpty()) {
        Text(
            text = "Nothing is hidden. Long-press an app in the drawer to hide it.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(24.dp),
        )
        return
    }

    LazyColumn(modifier = Modifier.fillMaxSize().navigationBarsPadding()) {
        items(items = hiddenApps, key = { it.key.serialize() }) { entry ->
            NavigationRow(
                title = entry.label,
                subtitle = entry.packageName,
                onClick = { onUnhide(entry) },
            )
        }
        item {
            Text(
                text = "Tap an app to show it in the drawer again.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(24.dp),
            )
        }
    }
}

@Composable
private fun AboutPage() {
    val version = rememberVersionName()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(24.dp),
    ) {
        Text("Umbreon", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Version $version",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(20.dp))
        Text(
            text = "A launcher that does one job. It holds no network permission at all, so it " +
                "cannot show an advertisement, load a recommendation, or report what you open — " +
                "not as a setting, but as a property of the app.",
            style = MaterialTheme.typography.bodyMedium,
        )
        Spacer(Modifier.height(16.dp))
        Text("What it never does", style = MaterialTheme.typography.titleSmall)
        Spacer(Modifier.height(8.dp))
        Text(
            text = "• No internet access\n" +
                "• No analytics, crash reporting or advertising SDKs\n" +
                "• No account, no sign-in, no cloud\n" +
                "• No background services and no scheduled work\n" +
                "• Icons and settings stay on the device",
            style = MaterialTheme.typography.bodyMedium,
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = "Permissions requested: none at runtime. The only manifest permission is the " +
                "one Android requires to host home-screen widgets.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
