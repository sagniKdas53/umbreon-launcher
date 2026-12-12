package io.github.sagnikdas53.umbreon.ui

import androidx.compose.material3.TextButton
import io.github.sagnikdas53.umbreon.data.AppSearch
import io.github.sagnikdas53.umbreon.data.PrivateSpace
import android.content.pm.ShortcutInfo
import android.Manifest
import android.content.ClipData
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.sagnikdas53.umbreon.R
import io.github.sagnikdas53.umbreon.data.AppEntry
import io.github.sagnikdas53.umbreon.data.ContactMatch
import io.github.sagnikdas53.umbreon.data.ContactsSearch
import io.github.sagnikdas53.umbreon.data.DrawerLayout
import io.github.sagnikdas53.umbreon.data.EnterAction
import io.github.sagnikdas53.umbreon.data.IconSpec
import io.github.sagnikdas53.umbreon.data.LauncherActions
import io.github.sagnikdas53.umbreon.data.LiveShortcut
import io.github.sagnikdas53.umbreon.data.AppShortcut
import io.github.sagnikdas53.umbreon.data.SearchExtras
import io.github.sagnikdas53.umbreon.data.SettingsShortcut
import io.github.sagnikdas53.umbreon.data.UmbreonSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import android.graphics.Rect as AndroidRect

/**
 * The app drawer: a search field over an alphabetical grid or list. Above the apps it can show
 * frequently used apps (empty query) or a calculation, settings pages and contacts (while typing).
 * Pressing enter opens the top result, which makes the drawer usable one-handed.
 */
@Composable
fun AppDrawer(
    apps: List<AppEntry>,
    query: String,
    settings: UmbreonSettings,
    iconSpec: IconSpec,
    autoFocus: Boolean,
    onQueryChange: (String) -> Unit,
    onAppClick: (AppEntry, AndroidRect) -> Unit,
    onAppLongClick: (AppEntry, AndroidRect) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    extras: SearchExtras = SearchExtras.NONE,
    frequent: List<AppEntry> = emptyList(),
    onExtraOpened: () -> Unit = {},
    shortcuts: List<LiveShortcut> = emptyList(),
    shortcutResults: List<LiveShortcut> = emptyList(),
    onShortcutClick: (LiveShortcut) -> Unit = {},
    onShortcutLongClick: (LiveShortcut) -> Unit = {},
    appShortcutResults: List<AppShortcut> = emptyList(),
    onAppShortcutClick: (AppShortcut) -> Unit = {},
    privateSpace: PrivateSpace? = null,
    privateApps: List<AppEntry> = emptyList(),
    onPrivateSpaceLocked: (Boolean) -> Unit = {},
) {
    val context = LocalContext.current
    val gridState = rememberLazyGridState()
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val scope = rememberCoroutineScope()

    LaunchedEffect(autoFocus) {
        if (autoFocus) {
            runCatching { focusRequester.requestFocus() }
            keyboard?.show()
        }
    }

    // Any new search starts at the top of the results.
    LaunchedEffect(query) {
        if (gridState.firstVisibleItemIndex > 0) gridState.scrollToItem(0)
    }

    val searching = query.isNotBlank()
    // An app whose name, or a word of it, starts with what was typed is almost always what the
    // person wants: it goes above settings pages and contacts, and Enter opens it.
    val appsFirst = searching && remember(apps, query) { AppSearch.isStrongMatch(apps.firstOrNull()?.searchKey, query) }
    val showFrequent = !searching && frequent.isNotEmpty()
    val showShortcuts = !searching && shortcuts.isNotEmpty()
    val isList = settings.drawerLayout == DrawerLayout.LIST

    fun openSettingsPage(shortcut: SettingsShortcut) {
        LauncherActions.openSettingsPage(context, shortcut.action)
        onExtraOpened()
    }

    fun dial(number: String) {
        LauncherActions.dial(context, number)
        onExtraOpened()
    }

    // A pinned shortcut already listed is not listed again as one of its app's actions.
    val actionResults = remember(appShortcutResults, shortcutResults) {
        if (shortcutResults.isEmpty()) appShortcutResults
        else {
            val pinned = shortcutResults.mapTo(HashSet()) { Triple(it.info.`package`, it.info.id, it.info.userHandle) }
            appShortcutResults.filterNot { Triple(it.info.`package`, it.info.id, it.info.userHandle) in pinned }
        }
    }

    fun openContact(contact: ContactMatch) {
        LauncherActions.openContact(context, contact.uri)
        onExtraOpened()
    }

    // The number waiting on the call permission dialog. Either answer still reaches the number:
    // allowed, it is called; declined, the dialer opens with it filled in.
    var pendingCall by rememberSaveable { mutableStateOf<String?>(null) }
    val callPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        pendingCall?.let { number -> LauncherActions.call(context, number) }
        pendingCall = null
        onExtraOpened()
    }

    /** One tap from search to a ringing phone, for a contact with one number or a default one. */
    fun callContact(contact: ContactMatch) {
        scope.launch {
            val number = withContext(Dispatchers.IO) { ContactsSearch.numberToCall(context, contact.id) }
            when {
                number == null -> openContact(contact)
                context.checkSelfPermission(Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED -> {
                    LauncherActions.call(context, number)
                    onExtraOpened()
                }
                else -> {
                    pendingCall = number
                    callPermission.launch(Manifest.permission.CALL_PHONE)
                }
            }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        TextField(
            value = query,
            onValueChange = onQueryChange,
            singleLine = true,
            placeholder = { Text(stringResource(R.string.search_apps)) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isEmpty()) {
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Default.Settings, contentDescription = stringResource(R.string.settings))
                    }
                } else {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(Icons.Default.Close, contentDescription = stringResource(R.string.clear))
                    }
                }
            },
            keyboardOptions = KeyboardOptions(
                imeAction = if (settings.enterAction == EnterAction.OPEN_FIRST) ImeAction.Go else ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(
                onGo = {
                    keyboard?.hide()
                    // Same order the rows are drawn in: number, a strongly matching app, settings,
                    // contacts, shortcuts, then apps. Actions inside apps match loosely shared words like "new", so they
                    // come last, only when no app matches. Extras still showing an earlier query
                    // (debounce, contact lookup) are skipped, so Enter never opens a result for
                    // text no longer in the field.
                    val current = if (extras.query == query) extras else SearchExtras.NONE
                    when {
                        current.dial != null -> dial(current.dial)
                        appsFirst && apps.isNotEmpty() -> onAppClick(apps.first(), AndroidRect())
                        current.settings.isNotEmpty() -> openSettingsPage(current.settings.first())
                        current.contacts.isNotEmpty() -> openContact(current.contacts.first())
                        shortcutResults.isNotEmpty() -> onShortcutClick(shortcutResults.first())
                        apps.isNotEmpty() -> onAppClick(apps.first(), AndroidRect())
                        actionResults.isNotEmpty() -> onAppShortcutClick(actionResults.first())
                    }
                },
                onDone = { keyboard?.hide() },
            ),
            shape = RoundedCornerShape(28.dp),
            colors = TextFieldDefaults.colors(
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                disabledIndicatorColor = Color.Transparent,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
                .focusRequester(focusRequester),
        )

        // Private Space sits at the end of the drawer, or, if the person tucked it away, turns up
        // only when they search for it. Its apps are in search results while it is unlocked.
        val showPrivate = privateSpace != null && (
            if (searching) isPrivateSpaceQuery(query)
            else settings.showPrivateSpace
        )
        if (apps.isEmpty() && extras.isEmpty && !showFrequent && !showShortcuts && shortcutResults.isEmpty() &&
            actionResults.isEmpty() && !showPrivate
        ) {
            Box(
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentAlignment = Alignment.TopCenter,
            ) {
                Text(
                    text = if (query.isBlank()) "" else stringResource(R.string.no_results, query),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(32.dp),
                )
            }
            return@Column
        }

        // Items above the apps, so the index can offset its jumps past them.
        val headerCount = if (searching) 0 else {
            (if (showShortcuts) 1 + shortcuts.size else 0) + (if (showFrequent) 2 else 0)
        }

        val showIndex = !searching && settings.showDrawerIndex && apps.size > 12
        val index = remember(apps, showIndex) { if (showIndex) DrawerIndex.build(apps) else DrawerIndex.EMPTY }

        // On tablets and in landscape the grid keeps phone-like cell sizes and is centred, rather
        // than stretching the chosen column count across the whole screen.
        Row(
            Modifier
                .align(Alignment.CenterHorizontally)
                .widthIn(max = (settings.drawerColumns * DRAWER_CELL_MAX_DP + 40).dp)
                .fillMaxWidth()
                .weight(1f)
                .imePadding()
        ) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(if (isList) 1 else settings.drawerColumns),
                state = gridState,
                contentPadding = PaddingValues(
                    start = 12.dp,
                    end = if (showIndex) 0.dp else 12.dp,
                    top = 8.dp,
                    bottom = 16.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(),
                ),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.weight(1f).fillMaxHeight(),
            ) {
                val hasOtherResults = extras.settings.isNotEmpty() || extras.contacts.isNotEmpty() ||
                    shortcutResults.isNotEmpty() || actionResults.isNotEmpty()

                // Settings pages, contacts, pinned shortcuts and actions inside apps.
                fun otherResults() {
                    for (shortcut in extras.settings) {
                        fullSpan("settings:${shortcut.action}") {
                            ExtraRow(
                                title = shortcut.title,
                                subtitle = "System settings",
                                leading = { Icon(Icons.Default.Settings, contentDescription = null) },
                                onClick = { openSettingsPage(shortcut) },
                            )
                        }
                    }
                    for (contact in extras.contacts) {
                        fullSpan("contact:${contact.id}") {
                            ExtraRow(
                                title = contact.name,
                                subtitle = "Contact",
                                leading = { Icon(Icons.Default.Person, contentDescription = null) },
                                onClick = { openContact(contact) },
                                trailing = {
                                    IconButton(onClick = { callContact(contact) }) {
                                        Icon(Icons.Default.Call, contentDescription = "Call ${contact.name}")
                                    }
                                },
                            )
                        }
                    }
                    for (shortcut in shortcutResults) {
                        fullSpan("shortcut-result:${shortcut.pin.serialize()}") {
                            ShortcutRow(shortcut, onShortcutClick, onShortcutLongClick)
                        }
                    }
                    for (action in actionResults) {
                        fullSpan("action:${action.id}") {
                            ShortcutIconRow(
                                info = action.info,
                                revision = action.revision,
                                title = action.label,
                                subtitle = action.appLabel,
                                onClick = { onAppShortcutClick(action) },
                            )
                        }
                    }
                }

                if (searching) {
                    extras.calculation?.let { result ->
                        fullSpan("calc") {
                            ExtraRow(
                                title = "= $result",
                                subtitle = "Tap to copy",
                                onClick = { copyToClipboard(context, result) },
                            )
                        }
                    }
                    extras.dial?.let { number ->
                        fullSpan("dial") {
                            ExtraRow(
                                title = number,
                                subtitle = "Open in the dialer",
                                leading = { Icon(Icons.Default.Call, contentDescription = null) },
                                onClick = { dial(number) },
                            )
                        }
                    }
                    if (!appsFirst) {
                        otherResults()
                        if ((hasOtherResults || !extras.isEmpty) && apps.isNotEmpty()) {
                            fullSpan("apps-header") { SectionLabel("Apps") }
                        }
                    }
                }
                if (showShortcuts) {
                    fullSpan("shortcuts-header") { SectionLabel("Shortcuts") }
                    for (shortcut in shortcuts) {
                        fullSpan("shortcut:${shortcut.pin.serialize()}") {
                            ShortcutRow(shortcut, onShortcutClick, onShortcutLongClick)
                        }
                    }
                }
                if (showFrequent) {
                    fullSpan("frequent-header") { SectionLabel("Frequently used") }
                    fullSpan("frequent") {
                        Row(Modifier.fillMaxWidth()) {
                            for (entry in frequent) {
                                AppTile(
                                    entry = entry,
                                    spec = iconSpec,
                                    iconSizeDp = settings.iconSizeDp,
                                    showLabel = settings.showDrawerLabels,
                                    onClick = { bounds -> onAppClick(entry, bounds) },
                                    onLongClick = { bounds -> onAppLongClick(entry, bounds) },
                                    labelColor = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            // Keep tiles the same width as the grid's when there are fewer of them.
                            repeat(settings.drawerColumns - frequent.size) { Box(Modifier.weight(1f)) }
                        }
                    }
                }

                items(items = apps, key = { it.key.serialize() }) { entry ->
                    if (isList) {
                        AppListRow(
                            entry = entry,
                            spec = iconSpec,
                            iconSizeDp = (settings.iconSizeDp * 0.8f).toInt().coerceAtLeast(32),
                            onClick = { bounds -> onAppClick(entry, bounds) },
                            onLongClick = { bounds -> onAppLongClick(entry, bounds) },
                        )
                    } else {
                        AppTile(
                            entry = entry,
                            spec = iconSpec,
                            iconSizeDp = settings.iconSizeDp,
                            showLabel = settings.showDrawerLabels,
                            onClick = { bounds -> onAppClick(entry, bounds) },
                            onLongClick = { bounds -> onAppLongClick(entry, bounds) },
                            labelColor = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
                if (appsFirst && hasOtherResults) {
                    fullSpan("more-header") { SectionLabel("More results") }
                    otherResults()
                }
                if (showPrivate && privateSpace != null) {
                    fullSpan("private-space") {
                        PrivateSpaceHeader(
                            locked = privateSpace.locked,
                            onLock = { onPrivateSpaceLocked(true) },
                            onUnlock = { onPrivateSpaceLocked(false) },
                            onInstall = { LauncherActions.installInPrivateSpace(context, privateSpace.user) },
                        )
                    }
                    // Also while a search for "private" is what revealed the container, so a tucked
                    // away space can still be browsed once unlocked.
                    if (!privateSpace.locked) {
                        items(items = privateApps, key = { "private:" + it.key.serialize() }) { entry ->
                            if (isList) {
                                AppListRow(
                                    entry = entry,
                                    spec = iconSpec,
                                    iconSizeDp = (settings.iconSizeDp * 0.8f).toInt().coerceAtLeast(32),
                                    onClick = { bounds -> onAppClick(entry, bounds) },
                                    onLongClick = { bounds -> onAppLongClick(entry, bounds) },
                                )
                            } else {
                                AppTile(
                                    entry = entry,
                                    spec = iconSpec,
                                    iconSizeDp = settings.iconSizeDp,
                                    showLabel = settings.showDrawerLabels,
                                    onClick = { bounds -> onAppClick(entry, bounds) },
                                    onLongClick = { bounds -> onAppLongClick(entry, bounds) },
                                    labelColor = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
            }

            if (showIndex && index.letters.isNotEmpty()) {
                AlphabetIndex(
                    letters = index.letters,
                    onLetter = { letter ->
                        val target = index.positions[letter] ?: return@AlphabetIndex
                        scope.launch { gridState.scrollToItem(headerCount + target) }
                    },
                    modifier = Modifier
                        .fillMaxHeight()
                        .padding(
                            top = 8.dp,
                            bottom = 16.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(),
                        ),
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ShortcutRow(
    shortcut: LiveShortcut,
    onClick: (LiveShortcut) -> Unit,
    onLongClick: (LiveShortcut) -> Unit,
) {
    ShortcutIconRow(
        info = shortcut.info,
        revision = shortcut.revision,
        title = shortcut.label,
        onClick = { onClick(shortcut) },
        onLongClick = { onLongClick(shortcut) },
    )
}

/** A shortcut with its own icon, as the app that published it drew it. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ShortcutIconRow(
    info: ShortcutInfo,
    revision: Long,
    title: String,
    onClick: () -> Unit,
    subtitle: String? = null,
    onLongClick: (() -> Unit)? = null,
) {
    val cache = LocalIconCache.current
    val sizePx = with(androidx.compose.ui.platform.LocalDensity.current) { 40.dp.toPx().toInt() }
    val identity = Triple(info.`package`, info.id, info.userHandle)
    var icon by remember(identity, revision) { mutableStateOf<androidx.compose.ui.graphics.ImageBitmap?>(null) }
    LaunchedEffect(identity, revision) { icon = cache.loadShortcut(info, sizePx) }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        val bitmap = icon
        if (bitmap != null) {
            androidx.compose.foundation.Image(bitmap, contentDescription = null, modifier = Modifier.size(40.dp))
        } else {
            Box(Modifier.size(40.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

private val PRIVATE_SPACE_KEY = AppSearch.Prepared("Private space")

/** "pri", "private sp", "space": at least three letters from the start of a word. */
internal fun isPrivateSpaceQuery(query: String): Boolean {
    val normalized = AppSearch.normalize(query)
    return normalized.length >= 3 && AppSearch.score(PRIVATE_SPACE_KEY, normalized) > 7_000
}

/** The Private Space container's title bar, with its lock and, while open, an install button. */
@Composable
private fun PrivateSpaceHeader(
    locked: Boolean,
    onLock: () -> Unit,
    onUnlock: () -> Unit,
    onInstall: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp)
            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(20.dp))
            .clickable(enabled = locked, onClick = onUnlock)
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Icon(Icons.Default.Lock, contentDescription = null)
        Column(Modifier.weight(1f)) {
            Text("Private space", style = MaterialTheme.typography.titleMedium)
            Text(
                if (locked) "Locked. Tap to unlock" else "Unlocked",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (!locked) {
            TextButton(onClick = onInstall) { Text("Install") }
            TextButton(onClick = onLock) { Text("Lock") }
        }
    }
}

private fun LazyGridScope.fullSpan(key: String, content: @Composable () -> Unit) {
    item(key = key, span = { GridItemSpan(maxLineSpan) }) { content() }
}

private fun copyToClipboard(context: Context, text: String) {
    val clipboard = context.getSystemService(ClipboardManager::class.java) ?: return
    clipboard.setPrimaryClip(ClipData.newPlainText("Result", text))
    Toast.makeText(context, "Copied $text", Toast.LENGTH_SHORT).show()
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 8.dp, top = 8.dp, bottom = 4.dp),
    )
}

@Composable
private fun ExtraRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        if (leading != null) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .background(MaterialTheme.colorScheme.secondaryContainer, CircleShape),
            ) { leading() }
        }
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        trailing?.invoke()
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppListRow(
    entry: AppEntry,
    spec: IconSpec,
    iconSizeDp: Int,
    onClick: (AndroidRect) -> Unit,
    onLongClick: (AndroidRect) -> Unit,
) {
    var bounds by remember { mutableStateOf(AndroidRect()) }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .onGloballyPositioned { bounds = it.boundsInWindow().toAndroidRect() }
            .combinedClickable(onClick = { onClick(bounds) }, onLongClick = { onLongClick(bounds) })
            .padding(horizontal = 8.dp, vertical = 6.dp),
    ) {
        BadgedIcon(entry, spec, iconSizeDp)
        val isNew = entry.key.serialize() in LocalNewApps.current
        Text(
            if (isNew) "• ${entry.label}" else entry.label,
            style = MaterialTheme.typography.bodyLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private fun Rect.toAndroidRect() = AndroidRect(left.toInt(), top.toInt(), right.toInt(), bottom.toInt())

/** Letters for the fast-scroll index and the first app position under each. */
internal class DrawerIndex(val letters: List<Char>, val positions: Map<Char, Int>) {
    companion object {
        val EMPTY = DrawerIndex(emptyList(), emptyMap())

        fun letterOf(label: String): Char {
            val first = label.trim().firstOrNull()?.uppercaseChar() ?: return '#'
            val plain = java.text.Normalizer.normalize(first.toString(), java.text.Normalizer.Form.NFD).first()
            return if (plain in 'A'..'Z') plain else '#'
        }

        fun build(apps: List<AppEntry>): DrawerIndex = fromLabels(apps.map { it.label })

        fun fromLabels(labels: List<String>): DrawerIndex {
            val positions = LinkedHashMap<Char, Int>()
            labels.forEachIndexed { position, label -> positions.putIfAbsent(letterOf(label), position) }
            val letters = positions.keys.sortedWith(compareBy<Char> { it == '#' }.thenBy { it })
            return DrawerIndex(letters, positions)
        }
    }
}

/** A vertical strip of letters; tap or drag along it to jump through the drawer. */
@Composable
private fun AlphabetIndex(
    letters: List<Char>,
    onLetter: (Char) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    var height by remember { mutableIntStateOf(0) }
    var active by remember { mutableStateOf<Char?>(null) }
    // The gesture handlers below restart only when the letters change, so read the jump through
    // updated state: it captures item positions that move when apps are hidden or rows added.
    val currentOnLetter by rememberUpdatedState(onLetter)

    fun select(y: Float) {
        if (height <= 0 || letters.isEmpty()) return
        val slot = ((y / height) * letters.size).toInt().coerceIn(0, letters.lastIndex)
        val letter = letters[slot]
        if (letter != active) {
            active = letter
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            currentOnLetter(letter)
        }
    }

    Column(
        verticalArrangement = Arrangement.SpaceEvenly,
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .width(28.dp)
            .onSizeChanged { height = it.height }
            .pointerInput(letters) {
                detectTapGestures(onPress = { offset -> select(offset.y); tryAwaitRelease(); active = null })
            }
            .pointerInput(letters) {
                detectVerticalDragGestures(
                    onDragStart = { offset -> select(offset.y) },
                    onDragEnd = { active = null },
                    onDragCancel = { active = null },
                    onVerticalDrag = { change, _ -> select(change.position.y) },
                )
            },
    ) {
        for (letter in letters) {
            Text(
                text = letter.toString(),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (letter == active) FontWeight.Bold else FontWeight.Normal,
                color = if (letter == active) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/** Widest a drawer cell may get before the grid stops growing and centres instead. */
private const val DRAWER_CELL_MAX_DP = 140
