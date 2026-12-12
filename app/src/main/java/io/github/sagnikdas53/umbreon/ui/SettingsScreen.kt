package io.github.sagnikdas53.umbreon.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.Alignment
import io.github.sagnikdas53.umbreon.data.HideLevel
import androidx.compose.runtime.LaunchedEffect
import io.github.sagnikdas53.umbreon.system.AppLock
import android.Manifest
import io.github.sagnikdas53.umbreon.data.FolderShape
import io.github.sagnikdas53.umbreon.data.SearchBarPosition
import io.github.sagnikdas53.umbreon.data.HomeLayout
import io.github.sagnikdas53.umbreon.data.ColorSource
import io.github.sagnikdas53.umbreon.data.AppTransition
import io.github.sagnikdas53.umbreon.data.BadgeStyle
import io.github.sagnikdas53.umbreon.system.BadgeListener
import androidx.compose.runtime.produceState
import io.github.sagnikdas53.umbreon.UmbreonApp
import io.github.sagnikdas53.umbreon.data.IconPackInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import android.net.Uri
import android.provider.DocumentsContract
import android.text.format.DateUtils
import io.github.sagnikdas53.umbreon.data.FileBackup
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import io.github.sagnikdas53.umbreon.data.ContactsSearch
import io.github.sagnikdas53.umbreon.data.DrawerLayout
import io.github.sagnikdas53.umbreon.data.EnterAction
import android.os.Build
import androidx.activity.compose.BackHandler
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

enum class SettingsPage { Root, HiddenApps, Gestures, About }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: LauncherViewModel,
    settings: UmbreonSettings,
    hiddenApps: List<AppEntry>,
    onManageWidgets: () -> Unit,
    onExportSettings: () -> Unit,
    onRestoreSettings: () -> Unit,
    onChooseBackupFolder: () -> Unit,
    onExportImages: () -> Unit,
    onImportImages: () -> Unit,
    onChooseWallpaper: () -> Unit,
    onClose: () -> Unit,
    startPage: SettingsPage = SettingsPage.Root,
) {
    var page by remember { mutableStateOf(startPage) }
    // Opened straight onto a page (the hidden-apps gesture), Back leaves settings from there.
    fun back() {
        if (page == SettingsPage.Root || page == startPage) onClose() else page = SettingsPage.Root
    }
    val context = LocalContext.current
    val unlocked by AppLock.unlocked.collectAsStateWithLifecycle()
    val privateSpace by viewModel.privateSpace.collectAsStateWithLifecycle()

    // The list of hidden apps closes again when the lock comes back on.
    LaunchedEffect(page, settings.lockHiddenApps, unlocked) {
        if (page == SettingsPage.HiddenApps && settings.lockHiddenApps && !unlocked) {
            if (startPage == SettingsPage.HiddenApps) onClose() else page = SettingsPage.Root
        }
    }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            TopAppBar(
                title = {
                    Text(
                        when (page) {
                            SettingsPage.Root -> "Umbreon settings"
                            SettingsPage.HiddenApps -> "Hidden apps"
                            SettingsPage.Gestures -> "Gestures"
                            SettingsPage.About -> "About"
                        }
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = ::back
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
                    hiddenLocked = settings.lockHiddenApps && !unlocked,
                    privateSpaceExists = privateSpace != null,
                    onManageWidgets = onManageWidgets,
                    onExportSettings = onExportSettings,
                    onRestoreSettings = onRestoreSettings,
                    onChooseBackupFolder = onChooseBackupFolder,
                    onExportImages = onExportImages,
                    onImportImages = onImportImages,
                    onChooseWallpaper = onChooseWallpaper,
                    onOpenHidden = {
                        if (!settings.lockHiddenApps || unlocked) page = SettingsPage.HiddenApps
                        else AppLock.authenticate(context, "Show hidden apps") { ok -> if (ok) page = SettingsPage.HiddenApps }
                    },
                    onOpenGestures = { page = SettingsPage.Gestures },
                    onOpenAbout = { page = SettingsPage.About },
                )

                SettingsPage.HiddenApps -> HiddenAppsList(
                    hiddenApps = hiddenApps,
                    settings = settings,
                    onSetHidden = viewModel::setHidden,
                )

                SettingsPage.Gestures -> {
                    val apps by viewModel.drawerApps.collectAsStateWithLifecycle()
                    GestureSettingsPage(
                        settings = settings,
                        apps = apps,
                        iconSpec = rememberIconSpec(settings),
                        onChange = { type, binding ->
                            viewModel.update { it.copy(gestures = it.gestures + (type to binding)) }
                        },
                    )
                }

                SettingsPage.About -> AboutPage()
            }
        }
    }

    // Back inside settings goes up one level before leaving the screen entirely.
    BackHandler { back() }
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
    hiddenLocked: Boolean,
    privateSpaceExists: Boolean,
    onManageWidgets: () -> Unit,
    onExportSettings: () -> Unit,
    onRestoreSettings: () -> Unit,
    onChooseBackupFolder: () -> Unit,
    onExportImages: () -> Unit,
    onImportImages: () -> Unit,
    onChooseWallpaper: () -> Unit,
    onOpenHidden: () -> Unit,
    onOpenGestures: () -> Unit,
    onOpenAbout: () -> Unit,
) {
    val context = LocalContext.current
    val version = rememberVersionName()
    val backup = (context.applicationContext as UmbreonApp).backup
    val backupFolder by backup.folder.collectAsStateWithLifecycle()
    val autoBackup by backup.auto.collectAsStateWithLifecycle()
    val lastBackup by backup.lastBackup.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    // Contact search is the only feature here that needs a runtime permission. It is switched on
    // only once the person grants it, and the permission is checked again before every query.
    val contactsPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) viewModel.update { it.copy(searchContacts = true) }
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
        item {
            // Wallpaper colours need Android 12; older phones choose between the other two.
            val sources = ColorSource.entries.filter { it != ColorSource.WALLPAPER || Build.VERSION.SDK_INT >= Build.VERSION_CODES.S }
            ChoiceRow(
                title = "Colours",
                options = sources,
                selected = settings.colorSource.takeIf { it in sources } ?: ColorSource.UMBREON,
                labelOf = {
                    when (it) {
                        ColorSource.WALLPAPER -> "From wallpaper"
                        ColorSource.UMBREON -> "Umbreon gold"
                        ColorSource.CUSTOM -> "Custom colour"
                    }
                },
                onSelect = { value -> viewModel.update { it.copy(colorSource = value) } },
            )
        }
        if (settings.colorSource == ColorSource.CUSTOM) {
            item {
                var picking by remember { mutableStateOf(false) }
                NavigationRow(
                    title = "Pick colour",
                    subtitle = String.format("#%06X", settings.customColor and 0xFFFFFF),
                    onClick = { picking = true },
                )
                if (picking) {
                    ColorPickerDialog(
                        initial = settings.customColor,
                        onPick = { color -> viewModel.update { it.copy(customColor = color) } },
                        onDismiss = { picking = false },
                    )
                }
            }
        }

        item { SectionHeader("Icons") }
        item {
            val packs by produceState(initialValue = emptyList<IconPackInfo>()) {
                value = withContext(Dispatchers.IO) {
                    (context.applicationContext as UmbreonApp).iconPacks.installed()
                }
            }
            val options = listOf<IconPackInfo?>(null) + packs
            ChoiceRow(
                title = "Icon pack",
                options = options,
                selected = options.firstOrNull { it?.packageName == settings.iconPack },
                labelOf = { it?.label ?: "None" },
                onSelect = { pack -> viewModel.update { it.copy(iconPack = pack?.packageName) } },
            )
        }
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
            ChoiceRow(
                title = "App animations",
                options = AppTransition.entries,
                selected = settings.appTransition,
                labelOf = {
                    when (it) {
                        AppTransition.SYSTEM -> "System"
                        AppTransition.FADE -> "Fade"
                        AppTransition.NONE -> "None"
                    }
                },
                onSelect = { value -> viewModel.update { it.copy(appTransition = value) } },
            )
        }
        item {
            SwitchRow(
                title = "Lock layout",
                subtitle = "Stop pinning, folder changes and widget edits by accident",
                checked = settings.lockLayout,
                onCheckedChange = { value -> viewModel.update { it.copy(lockLayout = value) } },
            )
        }
        item {
            StepperRow(
                title = "Home grid columns",
                value = settings.homeColumns,
                range = HomeLayout.MIN_COLUMNS..HomeLayout.MAX_COLUMNS,
                onValueChange = { value -> viewModel.update { it.copy(homeColumns = value) } },
                format = { "$it" },
            )
        }
        item {
            StepperRow(
                title = "Home grid rows",
                value = settings.homeRows,
                range = HomeLayout.MIN_ROWS..HomeLayout.MAX_ROWS,
                onValueChange = { value -> viewModel.update { it.copy(homeRows = value) } },
                format = { "$it" },
            )
        }
        item {
            SwitchRow(
                title = "App names on home",
                checked = settings.showHomeLabels,
                onCheckedChange = { value -> viewModel.update { it.copy(showHomeLabels = value) } },
            )
        }
        item {
            SwitchRow(
                title = "Search bar",
                subtitle = "A search bar on home that opens the drawer ready to type",
                checked = settings.homeSearchBar,
                onCheckedChange = { value -> viewModel.update { it.copy(homeSearchBar = value) } },
            )
        }
        if (settings.homeSearchBar) {
            item {
                ChoiceRow(
                    title = "Search bar position",
                    options = SearchBarPosition.entries,
                    selected = settings.searchBarPosition,
                    labelOf = { if (it == SearchBarPosition.TOP) "Top" else "Above the dock" },
                    onSelect = { value -> viewModel.update { it.copy(searchBarPosition = value) } },
                )
            }
        }
        item {
            StepperRow(
                title = "Dock background",
                value = settings.dockBackgroundAlpha,
                range = 0..100,
                onValueChange = { value -> viewModel.update { it.copy(dockBackgroundAlpha = value) } },
                format = { if (it == 0) "Off" else "$it%" },
            )
        }
        item {
            ChoiceRow(
                title = "Folder shape",
                options = FolderShape.entries,
                selected = settings.folderShape,
                labelOf = { it.name.lowercase().replaceFirstChar(Char::uppercase) },
                onSelect = { value -> viewModel.update { it.copy(folderShape = value) } },
            )
        }
        item {
            SwitchRow(
                title = "Sort folders A to Z",
                checked = settings.sortFolders,
                onCheckedChange = { value -> viewModel.update { it.copy(sortFolders = value) } },
            )
        }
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
                onValueChange = { value -> viewModel.setDockColumns(value) },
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
                subtitle = when {
                    settings.lockLayout -> "Turn off Lock layout to change widgets"
                    settings.widgets.isEmpty() -> "None yet"
                    else -> "${settings.widgets.size} on the home screen"
                },
                enabled = !settings.lockLayout,
                onClick = onManageWidgets,
            )
        }

        item { SectionHeader("App drawer") }
        item {
            SwitchRow(
                title = "Mark new apps",
                subtitle = "A dot before apps installed in the last three days, until you open them",
                checked = settings.markNewApps,
                onCheckedChange = { value -> viewModel.update { it.copy(markNewApps = value) } },
            )
        }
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
                subtitle = when {
                    hiddenLocked -> "Locked"
                    hiddenCount == 0 -> "None"
                    else -> "$hiddenCount hidden"
                },
                onClick = onOpenHidden,
            )
        }
        if (privateSpaceExists) {
            item {
                SwitchRow(
                    title = "Show Private Space in the drawer",
                    subtitle = "Off, it only appears when you search for \"private\"",
                    checked = settings.showPrivateSpace,
                    onCheckedChange = { value -> viewModel.update { it.copy(showPrivateSpace = value) } },
                )
            }
        }
        item {
            val context = LocalContext.current
            SwitchRow(
                title = "Lock hidden apps",
                subtitle = "Ask for your fingerprint or screen-lock PIN before showing apps hidden from search",
                checked = settings.lockHiddenApps,
                onCheckedChange = { value ->
                    when {
                        value && !AppLock.isAvailable(context) ->
                            Toast.makeText(context, "Set a screen lock in system settings first", Toast.LENGTH_LONG).show()
                        // Turning it on confirms the owner can unlock; turning it off needs them too.
                        else -> AppLock.authenticate(context, if (value) "Lock hidden apps" else "Stop locking hidden apps") { ok ->
                            if (ok) {
                                viewModel.update { it.copy(lockHiddenApps = value) }
                                // Locked from this moment, not from the next time home is left.
                                if (value) AppLock.relock()
                            }
                        }
                    }
                },
            )
        }

        item {
            ChoiceRow(
                title = "Layout",
                options = DrawerLayout.entries,
                selected = settings.drawerLayout,
                labelOf = { if (it == DrawerLayout.GRID) "Grid" else "List" },
                onSelect = { value -> viewModel.update { it.copy(drawerLayout = value) } },
            )
        }
        item {
            SwitchRow(
                title = "A to Z index",
                subtitle = "Letters along the edge to jump through your apps",
                checked = settings.showDrawerIndex,
                onCheckedChange = { value -> viewModel.update { it.copy(showDrawerIndex = value) } },
            )
        }
        item {
            SwitchRow(
                title = "Most used apps at the top",
                subtitle = "Counts the apps you open from Umbreon, on this phone only. No extra " +
                    "permission, never in backups, and erased when you turn this off.",
                checked = settings.trackUsage,
                onCheckedChange = { value -> viewModel.update { it.copy(trackUsage = value) } },
            )
        }
        item {
            NavigationRow(
                title = "Clear usage history",
                subtitle = "Forget every launch counted so far",
                onClick = {
                    viewModel.clearUsage()
                    Toast.makeText(context, "Usage history cleared", Toast.LENGTH_SHORT).show()
                },
            )
        }

        item { SectionHeader("Badges") }
        item {
            SwitchRow(
                title = "Unread badges",
                subtitle = "Needs notification access. Counts stay in memory on this phone.",
                checked = settings.badges,
                onCheckedChange = { value ->
                    // The app connects or disconnects the listener whenever this setting
                    // changes, including through a restore, so only the grant is handled here.
                    viewModel.update { it.copy(badges = value) }
                    if (value && !BadgeListener.isGranted(context)) BadgeListener.openSettings(context)
                },
            )
        }
        if (settings.badges) {
            item {
                ChoiceRow(
                    title = "Badge style",
                    options = BadgeStyle.entries,
                    selected = settings.badgeStyle,
                    labelOf = { if (it == BadgeStyle.DOT) "Dot" else "Number" },
                    onSelect = { value -> viewModel.update { it.copy(badgeStyle = value) } },
                )
            }
            item {
                NavigationRow(
                    title = "Notification access",
                    subtitle = if (BadgeListener.isGranted(context)) "Granted" else "Not granted yet. Tap to allow Umbreon badges.",
                    onClick = { BadgeListener.openSettings(context) },
                )
            }
        }

        item { SectionHeader("Gestures") }
        item {
            NavigationRow(
                title = "Home-screen gestures",
                subtitle = "Swipes, double tap, pinch and the home button",
                onClick = onOpenGestures,
            )
        }

        item { SectionHeader("Search") }
        item {
            SwitchRow(
                title = "Hidden apps in search",
                subtitle = if (settings.searchHiddenApps) {
                    "Apps hidden from the drawer only can be found by name. Apps hidden from search never show."
                } else {
                    "No hidden app shows in search"
                },
                checked = settings.searchHiddenApps,
                onCheckedChange = { value -> viewModel.update { it.copy(searchHiddenApps = value) } },
            )
        }
        item {
            ChoiceRow(
                title = "Enter key",
                options = EnterAction.entries,
                selected = settings.enterAction,
                labelOf = { if (it == EnterAction.OPEN_FIRST) "Open the first result" else "Close the keyboard" },
                onSelect = { value -> viewModel.update { it.copy(enterAction = value) } },
            )
        }
        item {
            SwitchRow(
                title = "Calculator",
                subtitle = "Type a sum like 12*7 to see the answer",
                checked = settings.searchCalculator,
                onCheckedChange = { value -> viewModel.update { it.copy(searchCalculator = value) } },
            )
        }
        item {
            SwitchRow(
                title = "Actions inside apps",
                subtitle = "Find shortcuts like New tab or Compose, from the apps on this phone",
                checked = settings.searchAppShortcuts,
                onCheckedChange = { value -> viewModel.update { it.copy(searchAppShortcuts = value) } },
            )
        }
        item {
            SwitchRow(
                title = "Phone numbers",
                subtitle = "Type a number to open it in the dialer",
                checked = settings.searchDial,
                onCheckedChange = { value -> viewModel.update { it.copy(searchDial = value) } },
            )
        }
        item {
            SwitchRow(
                title = "System settings",
                subtitle = "Find pages like Wi-Fi or Battery",
                checked = settings.searchSystemSettings,
                onCheckedChange = { value -> viewModel.update { it.copy(searchSystemSettings = value) } },
            )
        }
        item {
            SwitchRow(
                title = "Contacts",
                subtitle = "Needs contacts permission. Matches are shown here only, never stored or sent.",
                checked = settings.searchContacts && ContactsSearch.isPermitted(context),
                onCheckedChange = { value ->
                    when {
                        !value -> viewModel.update { it.copy(searchContacts = false) }
                        ContactsSearch.isPermitted(context) -> viewModel.update { it.copy(searchContacts = true) }
                        else -> contactsPermission.launch(Manifest.permission.READ_CONTACTS)
                    }
                },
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
                subtitle = "Your phone's own wallpaper app",
                onClick = { LauncherActions.openWallpaperPicker(context) },
            )
        }
        item {
            NavigationRow(
                title = "Wallpaper from your photos",
                subtitle = "Umbreon keeps a copy, so it can go in the icons and wallpaper zip",
                onClick = onChooseWallpaper,
            )
        }

        item { SectionHeader("Backup") }
        item {
            NavigationRow(
                title = "Backup folder",
                subtitle = backupFolder?.let { folderName(it) } ?: "Not chosen. Backups stay on this device as a file.",
                onClick = onChooseBackupFolder,
            )
        }
        if (backupFolder != null) {
            item {
                SwitchRow(
                    title = "Back up automatically",
                    subtitle = "Rewrite ${FileBackup.FILE_NAME} a few seconds after any change",
                    checked = autoBackup,
                    onCheckedChange = backup::setAuto,
                )
            }
            item {
                NavigationRow(
                    title = "Back up now",
                    subtitle = if (lastBackup > 0) "Last backup ${formatTime(lastBackup)}" else "No backup yet",
                    onClick = {
                        scope.launch {
                            val ok = withContext(Dispatchers.IO) { backup.backupNow() }
                            Toast.makeText(context, if (ok) "Backed up" else "Backup failed", Toast.LENGTH_SHORT).show()
                        }
                    },
                )
            }
            item {
                NavigationRow(
                    title = "Restore from backup folder",
                    onClick = {
                        scope.launch {
                            val ok = withContext(Dispatchers.IO) { backup.restoreFromFolder() }
                            val message = if (ok) "Settings restored" else "No readable backup in that folder"
                            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                        }
                    },
                )
            }
        }
        item {
            NavigationRow(
                title = "Export settings to a file",
                subtitle = "Write a JSON file anywhere you choose",
                onClick = onExportSettings,
            )
        }
        item {
            NavigationRow(
                title = "Import settings from a file",
                onClick = onRestoreSettings,
            )
        }
        item {
            NavigationRow(
                title = "Export icons and wallpaper",
                subtitle = "A zip of icons made from pictures and the wallpaper set from photos",
                onClick = onExportImages,
            )
        }
        item {
            NavigationRow(
                title = "Import icons and wallpaper",
                onClick = onImportImages,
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
    settings: UmbreonSettings,
    onSetHidden: (AppEntry, HideLevel) -> Unit,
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

    val context = LocalContext.current
    val view = LocalView.current
    LazyColumn(modifier = Modifier.fillMaxSize().navigationBarsPadding()) {
        items(items = hiddenApps, key = { it.key.serialize() }) { entry ->
            val fromSearch = settings.isHiddenFromSearch(entry.key)
            var menu by remember { mutableStateOf(false) }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    // Apps hidden from search too are opened from here.
                    .clickable { LauncherActions.launch(context, entry, null, view) }
                    .padding(start = 24.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
            ) {
                Column(Modifier.weight(1f)) {
                    Text(entry.label, style = MaterialTheme.typography.bodyLarge)
                    Text(
                        text = if (fromSearch) "Hidden from drawer and search" else "Hidden from drawer, found by search",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Box {
                    IconButton(onClick = { menu = true }) {
                        Icon(Icons.Default.MoreVert, contentDescription = "Options for ${entry.label}")
                    }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(
                            text = { Text("Show in drawer") },
                            onClick = { menu = false; onSetHidden(entry, HideLevel.NONE) },
                        )
                        DropdownMenuItem(
                            text = { Text(if (fromSearch) "Let search find it" else "Hide from search too") },
                            onClick = {
                                menu = false
                                onSetHidden(entry, if (fromSearch) HideLevel.DRAWER else HideLevel.EVERYWHERE)
                            },
                        )
                    }
                }
            }
        }
        item {
            Text(
                text = "Tap an app to open it. Use its menu to show it in the drawer again or change whether search finds it.",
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

/** The last path segment of a picked folder, such as "Documents/Umbreon". */
private fun folderName(uri: Uri): String =
    runCatching { DocumentsContract.getTreeDocumentId(uri).substringAfter(':').ifEmpty { "Storage root" } }
        .getOrDefault(uri.toString())

private fun formatTime(millis: Long): String {
    val now = System.currentTimeMillis()
    // The platform says "0 minutes ago" for the first minute, which reads like a glitch.
    if (now - millis in 0 until DateUtils.MINUTE_IN_MILLIS) return "just now"
    return DateUtils.getRelativeTimeSpanString(millis, now, DateUtils.MINUTE_IN_MILLIS).toString()
}
