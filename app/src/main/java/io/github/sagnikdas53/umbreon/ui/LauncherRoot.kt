package io.github.sagnikdas53.umbreon.ui

import io.github.sagnikdas53.umbreon.UmbreonApp
import io.github.sagnikdas53.umbreon.system.AppLock
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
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
import androidx.compose.runtime.saveable.rememberSaveable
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.sagnikdas53.umbreon.data.AppEntry
import io.github.sagnikdas53.umbreon.data.AppKey
import io.github.sagnikdas53.umbreon.data.CustomIcons
import io.github.sagnikdas53.umbreon.data.ImageBackup
import io.github.sagnikdas53.umbreon.data.Wallpapers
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import io.github.sagnikdas53.umbreon.data.HomeLayout
import io.github.sagnikdas53.umbreon.data.WidgetEntry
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
    // The photo picker lives here, not in the customise dialog: leaving for the picker can relock
    // hidden apps, which closes that dialog, and the chosen picture must not be lost with it. The
    // app it is for is kept as a saved key, so it also survives Android recreating the activity.
    // Cancel clears it, so a picture still being read after Cancel is dropped. Each pick also
    // gets a number, so a slow read of an earlier pick never overrides a later one.
    var pickingPictureFor by rememberSaveable { mutableStateOf<String?>(null) }
    var pickRequest by rememberSaveable { mutableIntStateOf(0) }
    var pickedPicture by remember { mutableStateOf<Pair<String, String>?>(null) }
    val pickPicture = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        val key = pickingPictureFor ?: return@rememberLauncherForActivityResult
        val request = pickRequest
        if (uri == null) {
            pickingPictureFor = null
            return@rememberLauncherForActivityResult
        }
        scope.launch {
            val saved = withContext(Dispatchers.IO) { CustomIcons.save(context, uri) }
            // Cancelled, or another pick started, while the picture was read.
            if (pickingPictureFor != key || pickRequest != request) return@launch
            pickingPictureFor = null
            when {
                saved == null -> Toast.makeText(context, "Could not read that picture", Toast.LENGTH_SHORT).show()
                // Still customising: show it in the dialog, saved with the name on Save.
                customizing?.key?.serialize() == key -> pickedPicture = key to saved
                // A relock closed the dialog meanwhile: the person chose this picture, so use it.
                else -> viewModel.setIconOverride(key, saved)
            }
        }
    }
    var showAccessibilityDisclosure by remember { mutableStateOf(false) }
    var appMenu by remember { mutableStateOf<Pair<AppEntry, AndroidRect?>?>(null) }
    var widgetMenu by remember { mutableStateOf<WidgetEntry?>(null) }
    var resizingWidget by remember { mutableStateOf<Int?>(null) }
    val homeEntries by viewModel.homeEntries.collectAsStateWithLifecycle()

    val touchSlop = with(LocalDensity.current) { 12.dp.toPx() }
    val drag = remember { HomeDragState(touchSlop) }
    val haptics = LocalHapticFeedback.current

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

    // Icons made from pictures and the wallpaper set from photos go in a zip of their own, apart from the JSON.
    val exportImages = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val stream = checkNotNull(context.contentResolver.openOutputStream(uri))
                    stream.use { ImageBackup.export(context, settings.iconOverrides.values, it) }
                }.getOrNull()
            }
            val message = when {
                result == null -> "Export failed"
                result.icons == 0 && !result.wallpaper -> "Exported, but there were no picture icons or wallpaper to include"
                else -> "Exported ${result.icons} icon${if (result.icons == 1) "" else "s"}" + if (result.wallpaper) " and the wallpaper" else ""
            }
            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
        }
    }
    val importImages = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { ImageBackup.import(context, it) }
                }.getOrNull()
            }
            // Icons that were drawn before their pictures arrived are drawn again.
            if (result != null) (context.applicationContext as UmbreonApp).icons.invalidateAll()
            val message = when {
                result == null -> "That is not an Umbreon images zip"
                else -> "Restored ${result.icons} icon${if (result.icons == 1) "" else "s"}" + if (result.wallpaper) " and the wallpaper" else ""
            }
            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
        }
    }

    // Sets a wallpaper from the photo picker (no storage permission) and keeps a copy for the zip,
    // since Android 13+ lets no app read the wallpaper back.
    val chooseWallpaper = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val ok = withContext(Dispatchers.IO) { Wallpapers.setFrom(context, uri) }
            Toast.makeText(context, if (ok) "Wallpaper set" else "Could not use that picture", Toast.LENGTH_SHORT).show()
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
                    // Play requires the disclosure, and the person's consent, before opening settings.
                    showAccessibilityDisclosure = true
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

    /**
     * A long press on an app: the start of a drag, or, if the finger lifts without moving, the
     * app's menu. With the layout locked there is nothing to drag, so the menu opens at once.
     */
    fun appLongPress(entry: AppEntry, bounds: AndroidRect?, source: DragSource) {
        if (settings.lockLayout || entry.isPrivate) {
            appMenu = entry to bounds
            return
        }
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        drag.arm(DragPayload.App(entry, source)) { appMenu = entry to bounds }
    }

    fun widgetLongPress(widget: WidgetEntry) {
        if (settings.lockLayout) return
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        resizingWidget = null
        drag.arm(DragPayload.Widget(widget)) { widgetMenu = widget }
    }

    fun unpin(id: String) = viewModel.update { it.copy(favorites = it.favorites - id) }

    fun drop(payload: DragPayload, at: Offset) {
        val repo = viewModel.settingsRepository
        fun toast(text: String) = Toast.makeText(context, text, Toast.LENGTH_SHORT).show()

        if (drag.removeZone?.contains(at) == true) {
            when (payload) {
                is DragPayload.App -> when (payload.source) {
                    DragSource.HOME -> repo.removeHomeApp(payload.entry.key)
                    DragSource.DOCK -> unpin(payload.entry.key.serialize())
                    DragSource.DRAWER -> Unit
                }
                is DragPayload.Widget -> controller.removeWidget(payload.widget.id)
            }
            return
        }
        val dockGeometry = drag.dock
        val slot = if (settings.showDock && dockGeometry != null) dropSlot(at, dockGeometry) else null
        if (slot != null) {
            if (payload !is DragPayload.App) return
            if (repo.pinToDock(payload.entry.key, slot)) {
                if (payload.source == DragSource.HOME) repo.removeHomeApp(payload.entry.key)
            } else {
                toast("The dock is full")
            }
            return
        }
        val grid = drag.grid ?: return
        val cells = dropCells(payload, at, grid) ?: return
        val spot = resolveDrop(repo.current, payload, cells)
        if (spot == null) {
            toast(if (payload is DragPayload.Widget) "No room for that widget on this page" else "No room on this page")
            return
        }
        when (payload) {
            is DragPayload.App -> {
                if (repo.placeHomeApp(payload.entry.key, spot.page, spot.x, spot.y) && payload.source == DragSource.DOCK) {
                    unpin(payload.entry.key.serialize())
                }
            }
            is DragPayload.Widget -> repo.placeWidget(payload.widget.id, spot)
        }
    }

    drag.onStart = {
        appMenu = null
        widgetMenu = null
        resizingWidget = null
        // Dragging out of the drawer: let it slide away so home is there to drop on.
        if (sheetState.targetValue == SheetValue.Expanded) closeDrawer()
    }
    drag.onDrop = ::drop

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
            widgetMenu != null || resizingWidget != null || drag.active ||
            sheetState.currentValue == SheetValue.Expanded || query.isNotEmpty()
        showSettings = false
        widgetMenu = null
        resizingWidget = null
        drag.cancel()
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
    Box(Modifier.fillMaxSize().onSizeChanged { rootHeight = it.height }.trackDrags(drag)) {
        BottomSheetScaffold(
            scaffoldState = scaffoldState,
            sheetPeekHeight = 0.dp,
            sheetContainerColor = MaterialTheme.colorScheme.surface
                .copy(alpha = settings.drawerScrimAlpha / 100f),
            sheetContentColor = MaterialTheme.colorScheme.onSurface,
            sheetShadowElevation = 0.dp,
            sheetTonalElevation = 0.dp,
            sheetDragHandle = { BottomSheetDefaults.DragHandle() },
            // Material caps sheets at 640dp, which left the drawer a narrow panel in the middle of
            // tablets and landscape screens. The grid inside keeps its own centred width.
            sheetMaxWidth = Dp.Unspecified,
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
                    onAppLongClick = { entry, bounds -> appLongPress(entry, bounds, DragSource.DRAWER) },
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
                homeEntries = homeEntries,
                drag = drag,
                resizingWidget = resizingWidget,
                onResizeDone = { resizingWidget = null },
                onPlaceWidget = { id, cells -> viewModel.settingsRepository.placeWidget(id, cells) },
                onWidgetLongPress = ::widgetLongPress,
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
                onAppLongClick = ::appLongPress,
                onRemoveWidget = { id -> controller.removeWidget(id) },
                onClockClick = { LauncherActions.openClock(context) },
                onDateClick = { LauncherActions.openCalendar(context) },
            )
        }

        DragGhost(drag, iconSpec, settings.iconSizeDp)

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
                onExportImages = { exportImages.launch("umbreon-images.zip") },
                onImportImages = { importImages.launch(arrayOf("application/zip", "application/octet-stream", "*/*")) },
                onChooseWallpaper = {
                    chooseWallpaper.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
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

    widgetMenu?.let { widget ->
        WidgetMenuSheet(
            widget = widget,
            controller = controller,
            onResize = { resizingWidget = widget.id },
            onRemove = { controller.removeWidget(widget.id) },
            onDismiss = { widgetMenu = null },
        )
    }

    appMenu?.let { (entry, bounds) ->
        AppActionsSheet(
            entry = entry,
            bounds = bounds,
            settings = settings,
            iconSpec = iconSpec,
            onDismiss = { appMenu = null },
            onToggleFavorite = { viewModel.toggleFavorite(entry) },
            onToggleHome = {
                val repo = viewModel.settingsRepository
                if (settings.homeApps.any { it.key == entry.key.serialize() }) repo.removeHomeApp(entry.key)
                else repo.addHomeApp(entry.key)
            },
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
            onDismiss = { customizing = null; pickedPicture = null; pickingPictureFor = null },
            pickedPicture = pickedPicture?.takeIf { it.first == entry.key.serialize() }?.second,
            onPickPicture = {
                pickingPictureFor = entry.key.serialize()
                pickRequest++
                pickPicture.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
        )
    }

    if (showAccessibilityDisclosure) {
        AccessibilityDisclosureDialog(
            onAgree = {
                showAccessibilityDisclosure = false
                UmbreonAccessibilityService.openSettings(context)
            },
            onDismiss = { showAccessibilityDisclosure = false },
        )
    }
    if (showHomeMenu) {
        HomeMenuSheet(
            layoutLocked = settings.lockLayout,
            onDismiss = { showHomeMenu = false },
            onManageWidgets = { if (!settings.lockLayout) showWidgetPicker = true },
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
            onDismiss = { showWidgetManager = false },
        )
    }

    if (showWidgetPicker && !settings.lockLayout) {
        val grid = drag.grid
        val density = LocalDensity.current
        WidgetPickerSheet(
            controller = controller,
            columns = settings.homeColumns,
            rows = settings.homeRows,
            cellWidthDp = grid?.let { with(density) { it.cellWidth.toDp().value } } ?: 0f,
            cellHeightDp = grid?.let { with(density) { it.cellHeight.toDp().value } } ?: 0f,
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
