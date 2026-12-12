package io.github.sagnikdas53.umbreon.ui

import io.github.sagnikdas53.umbreon.UmbreonApp
import io.github.sagnikdas53.umbreon.system.AppLock
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.BottomSheetScaffold
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetScaffoldState
import androidx.compose.material3.rememberStandardBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.sagnikdas53.umbreon.data.AppEntry
import io.github.sagnikdas53.umbreon.data.AppKey
import io.github.sagnikdas53.umbreon.data.LiveShortcut
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import io.github.sagnikdas53.umbreon.data.DockItem
import io.github.sagnikdas53.umbreon.data.Folder
import io.github.sagnikdas53.umbreon.data.GestureAction
import io.github.sagnikdas53.umbreon.data.GestureType
import io.github.sagnikdas53.umbreon.system.UmbreonAccessibilityService
import io.github.sagnikdas53.umbreon.data.LauncherActions
import io.github.sagnikdas53.umbreon.widget.WidgetHostController
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import android.app.Activity
import android.graphics.Rect as AndroidRect

/**
 * Wires the whole launcher together: home underneath, the drawer as a sheet that can be pulled
 * over it, and settings as a full-screen layer above both.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LauncherRoot(
    viewModel: LauncherViewModel,
    controller: WidgetHostController,
    homeRequests: Int,
    settingsRequests: Int,
    homeOnHomeRequests: Int,
    startInSettings: Boolean,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val dock by viewModel.dock.collectAsStateWithLifecycle()
    val newApps by viewModel.newApps.collectAsStateWithLifecycle()
    val results by viewModel.searchResults.collectAsStateWithLifecycle()
    val hiddenApps by viewModel.hiddenApps.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()
    val extras by viewModel.searchExtras.collectAsStateWithLifecycle()
    val frequent by viewModel.frequentApps.collectAsStateWithLifecycle()
    val badges by viewModel.badges.collectAsStateWithLifecycle()
    val shortcuts by viewModel.shortcuts.collectAsStateWithLifecycle()
    val shortcutResults by viewModel.shortcutResults.collectAsStateWithLifecycle()
    val appShortcutResults by viewModel.appShortcutResults.collectAsStateWithLifecycle()
    val privateSpace by viewModel.privateSpace.collectAsStateWithLifecycle()
    val privateApps by viewModel.privateApps.collectAsStateWithLifecycle()
    var removingShortcut by remember { mutableStateOf<LiveShortcut?>(null) }

    val iconSpec = rememberIconSpec(settings)

    val sheetState = rememberStandardBottomSheetState(
        initialValue = SheetValue.PartiallyExpanded,
        skipHiddenState = true,
    )
    val scaffoldState = rememberBottomSheetScaffoldState(bottomSheetState = sheetState)

    var showSettings by remember { mutableStateOf(startInSettings) }
    // Settings opens on its main list, unless the hidden-apps gesture asked for that list instead.
    var settingsStartPage by remember { mutableStateOf(SettingsPage.Root) }
    var showHomeMenu by remember { mutableStateOf(false) }
    var showWidgetManager by remember { mutableStateOf(false) }
    var showWidgetPicker by remember { mutableStateOf(false) }
    var openFolder by remember { mutableStateOf<String?>(null) }
    var folderMenu by remember { mutableStateOf<DockItem.Group?>(null) }
    var addingToFolder by remember { mutableStateOf<AppEntry?>(null) }
    var customizing by remember { mutableStateOf<AppEntry?>(null) }
    var appMenu by remember { mutableStateOf<Pair<AppEntry, AndroidRect?>?>(null) }

    // Menus and dialogs keep their own copy of an entry, so one showing a hidden app would
    // outlive the lock (say, screen off and on again) and still offer Unhide. Close it.
    val hiddenUnlocked by AppLock.unlocked.collectAsStateWithLifecycle()
    val hiddenProtected = settings.lockHiddenApps && !hiddenUnlocked
    LaunchedEffect(hiddenProtected) {
        if (hiddenProtected) {
            if (appMenu?.first?.let { settings.isHiddenFromSearch(it.key) } == true) appMenu = null
            if (customizing?.let { settings.isHiddenFromSearch(it.key) } == true) customizing = null
        }
    }

    // A menu or dialog for a Private Space app holds its own copy of the entry, so it would
    // outlive the app leaving the list. Close it the moment the space locks or goes away.
    val privateOpen = privateSpace?.locked == false
    LaunchedEffect(privateOpen) {
        if (!privateOpen) {
            if (appMenu?.first?.isPrivate == true) appMenu = null
            if (customizing?.isPrivate == true) customizing = null
        }
    }

    // The settings file pickers are registered here rather than inside SettingsScreen so they
    // exist whether or not settings is on screen. A document picker can outlive this process, and
    // on the way back a result reaches only a launcher that has re-registered under the same key;
    // one that lives inside a screen the user is no longer on never gets that chance, so the
    // export or restore would end in silence.
    val exportSettings = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        // The result arrives on the main thread, but the provider behind the picked document may
        // be a remote one, so neither the write below nor the read further down happens here.
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    // A provider that hands back no stream has written nothing. Letting the safe
                    // call swallow that would report a backup the user does not actually have.
                    val stream = checkNotNull(context.contentResolver.openOutputStream(uri))
                    stream.use { it.write(viewModel.settingsRepository.exportJson().toByteArray()) }
                }.isSuccess
            }
            Toast.makeText(context, if (ok) "Settings exported" else "Export failed", Toast.LENGTH_SHORT).show()
        }
    }

    val chooseBackupFolder = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val backup = (context.applicationContext as UmbreonApp).backup
        scope.launch {
            // A folder that already holds a backup is most likely one being restored from, on a
            // new phone or after a reinstall. Never overwrite it here: offer restore instead.
            // setFolder() already paused automatic writes; a first backup here resumes them.
            val message = withContext(Dispatchers.IO) {
                // Off the main thread: it waits on the backup lock, which a slow provider can hold.
                backup.setFolder(uri)
                when (backup.hasBackup()) {
                    true -> "Found a backup in that folder. Tap Restore to load it, or Back up now to replace it. Automatic backups wait until then."
                    // Could not look inside: never guess "empty" and overwrite what may be there.
                    null -> "Could not read that folder. Tap Restore to load a backup from it, or Back up now to write one."
                    false -> if (backup.backupNow()) "Backed up to the chosen folder" else "Could not write to that folder"
                }
            }
            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
        }
    }

    val importSettings = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val text = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                }.getOrNull()
            }
            // Parsing and applying are cheap and touch the settings flow, so they stay here.
            val ok = text != null && viewModel.settingsRepository.importJson(text)
            Toast.makeText(context, if (ok) "Settings restored" else "Could not read that file", Toast.LENGTH_SHORT).show()
        }
    }

    val drawerOpen = sheetState.targetValue == SheetValue.Expanded
    var rootHeight by remember { mutableIntStateOf(0) }

    // How much of the home layer to draw: 1 with the drawer closed, 0 once it covers the screen.
    // Read only inside graphicsLayer, so dragging the drawer redraws without recomposing home.
    fun homeAlpha(): Float {
        if (rootHeight <= 0) return 1f
        val offset = runCatching { sheetState.requireOffset() }.getOrNull() ?: return 1f
        return (offset / rootHeight).coerceIn(0f, 1f)
    }

    fun closeDrawer() {
        scope.launch { sheetState.partialExpand() }
    }

    fun openDrawer() {
        scope.launch { sheetState.expand() }
    }

    // Set by the "search" gesture so the drawer opens with the keyboard up even when the
    // keyboard-with-drawer setting is off. Cleared as soon as the drawer closes again.
    var keyboardRequested by remember { mutableStateOf(false) }

    fun runGesture(type: GestureType) {
        val binding = settings.gesture(type)
        when (val action = binding.action) {
            GestureAction.NONE -> Unit
            GestureAction.OPEN_DRAWER -> openDrawer()
            GestureAction.OPEN_SEARCH -> {
                keyboardRequested = true
                openDrawer()
            }
            GestureAction.UMBREON_SETTINGS -> showSettings = true
            GestureAction.HIDDEN_APPS -> {
                val open = {
                    settingsStartPage = SettingsPage.HiddenApps
                    showSettings = true
                }
                if (settings.lockHiddenApps && !AppLock.unlocked.value) {
                    AppLock.authenticate(context, "Show hidden apps") { ok -> if (ok) open() }
                } else {
                    open()
                }
            }
            GestureAction.LAUNCH_APP -> {
                val key = binding.app?.let(AppKey::deserialize)
                val entry = key?.let { wanted -> viewModel.allApps.value.firstOrNull { it.key == wanted } }
                if (entry != null) {
                    val launch = {
                        LauncherActions.launch(context, entry, null, view)
                        viewModel.recordLaunch(entry)
                    }
                    // A gesture bound to an app hidden from search is a way into it, so it asks first.
                    if (settings.lockHiddenApps && settings.isHiddenFromSearch(entry.key) && !AppLock.unlocked.value) {
                        AppLock.authenticate(context, "Open hidden app") { ok -> if (ok) launch() }
                    } else {
                        launch()
                    }
                } else {
                    Toast.makeText(context, "That app is no longer installed", Toast.LENGTH_SHORT).show()
                }
            }
            GestureAction.NOTIFICATIONS, GestureAction.QUICK_SETTINGS,
            GestureAction.LOCK_SCREEN, GestureAction.RECENTS -> {
                if (!UmbreonAccessibilityService.isSupported(action)) {
                    Toast.makeText(context, "Needs Android 9 or newer", Toast.LENGTH_SHORT).show()
                } else if (!UmbreonAccessibilityService.perform(action)) {
                    Toast.makeText(
                        context,
                        "Turn on \"Umbreon gestures\" in Accessibility settings first",
                        Toast.LENGTH_LONG,
                    ).show()
                    UmbreonAccessibilityService.openSettings(context)
                }
            }
        }
    }

    fun openApp(entry: AppEntry, bounds: AndroidRect?) {
        LauncherActions.launch(context, entry, bounds?.takeIf { !it.isEmpty }, view)
        viewModel.recordLaunch(entry)
        closeDrawer()
        viewModel.clearQuery()
    }

    // A cold start lands on a clean home screen too. That used to fall out of the activity being
    // stateNotNeeded, which saved no state at all; it now saves state so the settings file pickers
    // can receive their results, and without this the drawer would come back expanded.
    LaunchedEffect(Unit) {
        viewModel.clearQuery()
        sheetState.partialExpand()
    }

    // Closes whatever is open. Returns whether anything was.
    suspend fun returnHome(): Boolean {
        val anythingOpen = showSettings || showHomeMenu || showWidgetManager || showWidgetPicker ||
            appMenu != null || openFolder != null || folderMenu != null || addingToFolder != null ||
            sheetState.currentValue == SheetValue.Expanded || query.isNotEmpty()
        showSettings = false
        openFolder = null
        folderMenu = null
        addingToFolder = null
        showHomeMenu = false
        showWidgetManager = false
        showWidgetPicker = false
        appMenu = null
        viewModel.clearQuery()
        // Home ends an unlock as surely as leaving the launcher does, even with nothing open.
        AppLock.relock()
        sheetState.partialExpand()
        return anythingOpen
    }

    // Pressing home closes whatever is open and returns to a clean home screen.
    LaunchedEffect(showSettings) { if (!showSettings) settingsStartPage = SettingsPage.Root }

    LaunchedEffect(homeRequests) {
        if (homeRequests > 0) returnHome()
    }

    // Home pressed while already looking at home: close what is open, or else run the gesture.
    LaunchedEffect(homeOnHomeRequests) {
        if (homeOnHomeRequests > 0 && !returnHome()) runGesture(GestureType.HOME_BUTTON)
    }

    // Another app asking for launcher preferences opens settings over whatever else is up.
    LaunchedEffect(settingsRequests) {
        if (settingsRequests > 0) {
            showHomeMenu = false
            showWidgetManager = false
            showWidgetPicker = false
            appMenu = null
            viewModel.clearQuery()
            sheetState.partialExpand()
            showSettings = true
        }
    }

    // A closed drawer should never come back still holding the last search, nor a focused
    // search box: focus left behind shows a blinking cursor on the next open and lets the keyboard
    // pop up on its own.
    LaunchedEffect(sheetState) {
        snapshotFlow { sheetState.currentValue }.collect { value ->
            if (value != SheetValue.Expanded) {
                // An unlock lasts for one visit to the drawer, not until the screen turns off.
                AppLock.relock()
                keyboardRequested = false
                viewModel.clearQuery()
                focusManager.clearFocus(force = true)
                keyboard?.hide()
            }
        }
    }

    // Status-bar icons: dark over the drawer's light surface, light over the wallpaper.
    val lightSurfaceShowing = drawerOpen || showSettings
    val darkTheme = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    LaunchedEffect(lightSurfaceShowing, darkTheme, view) {
        val window = (view.context as? Activity)?.window ?: return@LaunchedEffect
        val controllerCompat = WindowCompat.getInsetsController(window, view)
        val lightIcons = lightSurfaceShowing && !darkTheme
        controllerCompat.isAppearanceLightStatusBars = lightIcons
        controllerCompat.isAppearanceLightNavigationBars = lightIcons
    }

    CompositionLocalProvider(LocalBadges provides badges, LocalNewApps provides newApps) {
    Box(Modifier.fillMaxSize().onSizeChanged { rootHeight = it.height }) {
        BottomSheetScaffold(
            scaffoldState = scaffoldState,
            sheetPeekHeight = 0.dp,
            sheetContainerColor = MaterialTheme.colorScheme.surface
                .copy(alpha = settings.drawerScrimAlpha / 100f),
            sheetContentColor = MaterialTheme.colorScheme.onSurface,
            sheetShadowElevation = 0.dp,
            sheetTonalElevation = 0.dp,
            sheetDragHandle = { BottomSheetDefaults.DragHandle() },
            containerColor = Color.Transparent,
            contentColor = Color.White,
            sheetContent = {
                AppDrawer(
                    apps = results,
                    query = query,
                    settings = settings,
                    iconSpec = iconSpec,
                    autoFocus = drawerOpen && (settings.openKeyboardInDrawer || keyboardRequested),
                    onQueryChange = { value -> viewModel.setQuery(value) },
                    onAppClick = { entry, bounds -> openApp(entry, bounds) },
                    onAppLongClick = { entry, bounds -> appMenu = entry to bounds },
                    onOpenSettings = {
                        closeDrawer()
                        showSettings = true
                    },
                    extras = extras,
                    frequent = frequent,
                    shortcuts = shortcuts,
                    shortcutResults = shortcutResults,
                    onShortcutClick = { shortcut ->
                        LauncherActions.startShortcut(context, shortcut.info, null, view)
                        closeDrawer()
                        viewModel.clearQuery()
                    },
                    onShortcutLongClick = { shortcut -> if (!settings.lockLayout) removingShortcut = shortcut },
                    appShortcutResults = appShortcutResults,
                    privateSpace = privateSpace,
                    privateApps = privateApps,
                    onPrivateSpaceLocked = viewModel::setPrivateSpaceLocked,
                    onAppShortcutClick = { shortcut ->
                        LauncherActions.startShortcut(context, shortcut.info, null, view)
                        closeDrawer()
                        viewModel.clearQuery()
                    },
                    onExtraOpened = {
                        closeDrawer()
                        viewModel.clearQuery()
                    },
                )
            },
        ) {
            HomeScreen(
                modifier = Modifier.graphicsLayer {
                    val a = homeAlpha()
                    alpha = a
                    // Mid-drag, draw home (widgets and all) once into a cached layer and only
                    // fade that, instead of re-rendering every widget view on each frame.
                    // At rest it draws directly, so no full-screen texture is kept around.
                    compositingStrategy = if (a > 0f && a < 1f) CompositingStrategy.Offscreen else CompositingStrategy.Auto
                },
                settings = settings,
                dock = dock,
                onFolderClick = { folder -> openFolder = folder.folderId },
                onFolderLongClick = { folder -> if (!settings.lockLayout) folderMenu = folder },
                onSearchClick = {
                    keyboardRequested = true
                    openDrawer()
                },
                iconSpec = iconSpec,
                controller = controller,
                onGesture = ::runGesture,
                doubleTapEnabled = settings.gesture(GestureType.DOUBLE_TAP).action != GestureAction.NONE,
                onHomeMenu = { showHomeMenu = true },
                onAppClick = { entry, bounds -> openApp(entry, bounds) },
                onAppLongClick = { entry, bounds -> appMenu = entry to bounds },
                onRemoveWidget = { id -> controller.removeWidget(id) },
                onClockClick = { LauncherActions.openClock(context) },
                onDateClick = { LauncherActions.openCalendar(context) },
            )
        }

        if (showSettings) {
            SettingsScreen(
                viewModel = viewModel,
                settings = settings,
                hiddenApps = hiddenApps,
                onManageWidgets = { if (!settings.lockLayout) showWidgetManager = true },
                onExportSettings = { exportSettings.launch("umbreon-settings.json") },
                onRestoreSettings = {
                    importSettings.launch(arrayOf("application/json", "text/plain", "*/*"))
                },
                onChooseBackupFolder = { chooseBackupFolder.launch(null) },
                startPage = settingsStartPage,
                onClose = {
                    showSettings = false
                    settingsStartPage = SettingsPage.Root
                    AppLock.relock()
                },
            )
        }
    }

    }

    appMenu?.let { (entry, bounds) ->
        AppActionsSheet(
            entry = entry,
            bounds = bounds,
            settings = settings,
            iconSpec = iconSpec,
            onDismiss = { appMenu = null },
            onToggleFavorite = { viewModel.toggleFavorite(entry) },
            onSetHidden = { level -> viewModel.setHidden(entry, level) },
            onCustomize = { customizing = entry },
            onAddToFolder = { addingToFolder = entry },
            onRemoveFromFolder = { viewModel.removeFromFolder(entry) },
        )
    }

    openFolder?.let { id ->
        val folder = dock.firstOrNull { it is DockItem.Group && it.folderId == id } as? DockItem.Group
        if (folder == null) {
            openFolder = null
        } else {
            // The sheet is outside the provider above, so pass badges and new-app dots on.
            CompositionLocalProvider(LocalBadges provides badges, LocalNewApps provides newApps) {
            FolderSheet(
                folder = folder,
                spec = iconSpec,
                iconSizeDp = settings.iconSizeDp,
                showLabels = true,
                onAppClick = { entry, bounds -> openApp(entry, bounds) },
                onAppLongClick = { entry, bounds -> appMenu = entry to bounds },
                onDismiss = { openFolder = null },
            )
            }
        }
    }

    removingShortcut?.let { shortcut ->
        AlertDialog(
            onDismissRequest = { removingShortcut = null },
            title = { Text(shortcut.label) },
            text = { Text("Remove this shortcut from Umbreon?") },
            confirmButton = {
                TextButton(onClick = { viewModel.removeShortcut(shortcut); removingShortcut = null }) { Text("Remove") }
            },
            dismissButton = { TextButton(onClick = { removingShortcut = null }) { Text("Cancel") } },
        )
    }

    folderMenu?.let { folder ->
        FolderMenuDialog(
            folder = folder,
            onRename = { name -> viewModel.renameFolder(folder.folderId, name) },
            onDelete = { viewModel.deleteFolder(folder.folderId) },
            onDismiss = { folderMenu = null },
        )
    }

    addingToFolder?.let { entry ->
        AddToFolderDialog(
            folders = settings.folders.filterKeys { Folder.dockId(it) in settings.favorites },
            // Matches addToFolder, which frees the app's own dock slot before checking for room.
            dockFull = (settings.favorites - entry.key.serialize()).size >= settings.dockColumns,
            onPick = { id, name -> viewModel.addToFolder(entry, id, name) },
            onDismiss = { addingToFolder = null },
        )
    }

    customizing?.let { entry ->
        CustomizeAppDialog(
            entry = entry,
            iconSpec = iconSpec,
            onRename = { name -> viewModel.rename(entry, name) },
            onIcon = { icon -> viewModel.setIconOverride(entry, icon) },
            onDismiss = { customizing = null },
        )
    }

    if (showHomeMenu) {
        HomeMenuSheet(
            layoutLocked = settings.lockLayout,
            onDismiss = { showHomeMenu = false },
            onManageWidgets = { if (!settings.lockLayout) showWidgetManager = true },
            onOpenSettings = { showSettings = true },
        )
    }

    // Lock layout also closes these if it is switched on while they are open.
    LaunchedEffect(settings.lockLayout) {
        if (settings.lockLayout) {
            showWidgetManager = false
            showWidgetPicker = false
        }
    }
    if (showWidgetManager && !settings.lockLayout) {
        WidgetManagerSheet(
            widgets = settings.widgets,
            controller = controller,
            onAdd = { showWidgetPicker = true },
            onRemove = { id -> controller.removeWidget(id) },
            onResize = { id, height -> viewModel.settingsRepository.resizeWidget(id, height) },
            onMove = { id, delta -> viewModel.settingsRepository.moveWidget(id, delta) },
            onDismiss = { showWidgetManager = false },
        )
    }

    if (showWidgetPicker && !settings.lockLayout) {
        WidgetPickerSheet(
            controller = controller,
            onPick = { provider -> controller.requestWidget(provider) },
            onDismiss = { showWidgetPicker = false },
        )
    }

    // Back never walks off the home screen. Settings and the modal sheets each have their own
    // handler and this one stands aside for them -- it is registered last, so an enabled handler
    // here would win over theirs -- but at the root it stays enabled and does nothing, rather
    // than letting the default finish the launcher and reveal whatever app was last in front.
    val overlayOpen = appMenu != null || showHomeMenu || showWidgetManager || showWidgetPicker
    BackHandler(enabled = !showSettings && !overlayOpen) {
        if (drawerOpen) closeDrawer()
    }
}
