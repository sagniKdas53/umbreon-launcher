package io.github.sagnikdas53.umbreon.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach

/**
 * Backups are a plain JSON file in a folder the person picks once through the system folder
 * picker. No storage permission is needed, nothing goes to any cloud, and Android's own backup is
 * switched off, so this file is the only copy there is.
 *
 * The chosen folder is remembered on this device only. With auto-backup on, the file is rewritten
 * a few seconds after any settings change.
 */
class FileBackup(context: Context, private val settings: SettingsRepository) {

    private val appContext = context.applicationContext
    private val lock = Any()
    private val prefs = appContext.getSharedPreferences("umbreon_backup", Context.MODE_PRIVATE)

    private val _folder = MutableStateFlow(prefs.getString(KEY_FOLDER, null)?.let(Uri::parse))
    val folder: StateFlow<Uri?> = _folder.asStateFlow()

    private val _auto = MutableStateFlow(prefs.getBoolean(KEY_AUTO, false))
    val auto: StateFlow<Boolean> = _auto.asStateFlow()

    /**
     * True from the moment a folder is chosen until this device has written to it or restored from
     * it. Automatic writes are suspended meanwhile, so a backup already in a newly chosen folder
     * (one being restored on a new phone) is never replaced by a pending or later settings change
     * before the person taps Restore or Back up now.
     */
    @Volatile
    private var held = prefs.getBoolean(KEY_HELD, false)

    private val _lastBackup = MutableStateFlow(prefs.getLong(KEY_LAST, 0L))
    val lastBackup: StateFlow<Long> = _lastBackup.asStateFlow()

    /** Keeps the backup file up to date while auto-backup is on. */
    @OptIn(FlowPreview::class)
    fun start(scope: CoroutineScope) {
        settings.state
            .drop(1)
            .debounce(AUTO_DELAY_MS)
            .onEach { if (_auto.value && _folder.value != null) withContext(Dispatchers.IO) { backupNow(automatic = true) } }
            .launchIn(scope)
    }

    /** Remembers a folder returned by the system's folder picker, keeping access across reboots. */
    fun setFolder(uri: Uri) {
        runCatching {
            appContext.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
            )
        }
        _folder.value?.takeIf { it != uri }?.let { old ->
            runCatching {
                appContext.contentResolver.releasePersistableUriPermission(
                    old,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
                )
            }
        }
        synchronized(lock) {
            setHeld(true)
            prefs.edit().putString(KEY_FOLDER, uri.toString()).apply()
            _folder.value = uri
        }
    }

    fun setAuto(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO, enabled).apply()
        _auto.value = enabled
    }

    /**
     * Whether the chosen folder already holds an Umbreon backup, or null if the folder could not be
     * listed. Callers must treat null as "maybe": a failed listing is not an empty folder, and
     * writing on that guess could replace a backup the person meant to restore. Blocking.
     */
    fun hasBackup(): Boolean? {
        val tree = _folder.value ?: return false
        return runCatching { findFile(tree, FILE_NAME) != null || recoveryCopies(tree).isNotEmpty() }.getOrNull()
    }

    /**
     * Writes the backup file into the chosen folder. Blocking: call off the main thread.
     *
     * The new export goes to a temporary file first and replaces the old backup only once it has
     * been written and closed, so a full disk or a failing provider never destroys the last good
     * copy. Each attempt uses its own temporary name, and older ones left by an interrupted swap
     * are deleted only after this attempt has succeeded, so a recovery copy survives until a newer
     * complete copy exists. Writes are serialised, so an automatic backup and "Back up now" cannot interleave.
     */
    fun backupNow(automatic: Boolean = false): Boolean = synchronized(lock) {
        val tree = _folder.value ?: return false
        if (automatic && held) return false
        val resolver = appContext.contentResolver
        val ok = runCatching {
            val text = settings.exportJson().toByteArray()
            val earlier = recoveryCopies(tree)
            val temp = createFile(tree, tempName(System.currentTimeMillis())) ?: error("Could not create the backup file")
            try {
                checkNotNull(resolver.openOutputStream(temp, "wt")).use { it.write(text) }
            } catch (e: Exception) {
                // An incomplete copy is worse than none: restore would prefer it over older ones.
                runCatching { DocumentsContract.deleteDocument(resolver, temp) }
                throw e
            }

            // The new copy is complete. Swap it in by rename where the provider allows it, and
            // otherwise rewrite the real file, keeping the temporary copy until that succeeds.
            val old = findFile(tree, FILE_NAME)
            val renamed = runCatching {
                old?.let { DocumentsContract.deleteDocument(resolver, it) }
                DocumentsContract.renameDocument(resolver, temp, FILE_NAME)
            }.getOrNull()
            if (renamed == null) {
                val target = findFile(tree, FILE_NAME) ?: createFile(tree, FILE_NAME) ?: error("Could not create the backup file")
                checkNotNull(resolver.openOutputStream(target, "wt")).use { it.write(text) }
                runCatching { DocumentsContract.deleteDocument(resolver, temp) }
            }
            // The real file now holds a complete copy, so older recovery copies can go.
            for ((_, uri) in earlier) runCatching { DocumentsContract.deleteDocument(resolver, uri) }
        }.isSuccess
        if (ok) {
            setHeld(false)
            val now = System.currentTimeMillis()
            prefs.edit().putLong(KEY_LAST, now).apply()
            _lastBackup.value = now
        }
        ok
    }

    /**
     * Reads the backup file from the chosen folder back in. Blocking: call off the main thread.
     * Falls back to the newest temporary copy if the real file is missing or unreadable after an
     * interrupted swap.
     */
    fun restoreFromFolder(): Boolean = synchronized(lock) {
        val tree = _folder.value ?: return false
        val candidates = runCatching {
            listOfNotNull(findFile(tree, FILE_NAME)) + recoveryCopies(tree).map { it.second }
        }.getOrNull() ?: return false
        val restored = candidates.any { file ->
            val text = runCatching {
                appContext.contentResolver.openInputStream(file)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()
            text != null && settings.importJson(text)
        }
        // The folder's contents now match this device, so automatic backups may resume.
        if (restored) setHeld(false)
        restored
    }

    private fun setHeld(value: Boolean) {
        held = value
        prefs.edit().putBoolean(KEY_HELD, value).apply()
    }

    private fun findFile(tree: Uri, name: String): Uri? = children(tree).firstOrNull { it.first == name }?.second

    /** Temporary copies left in the folder, newest first. */
    private fun recoveryCopies(tree: Uri): List<Pair<String, Uri>> =
        children(tree).filter { isTempName(it.first) }.sortedWith(compareByDescending { tempOrder(it.first) })

    /**
     * Everything in the folder. Throws if the provider cannot list it, rather than answering with
     * an empty list that would make an existing backup look absent.
     */
    private fun children(tree: Uri): List<Pair<String, Uri>> {
        val parent = DocumentsContract.getTreeDocumentId(tree)
        val children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, parent)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
        )
        val cursor = checkNotNull(appContext.contentResolver.query(children, projection, null, null, null)) {
            "Could not list the backup folder"
        }
        return cursor.use {
            // A provider still fetching the listing (network-backed folders) gives a partial one.
            check(!it.extras.getBoolean(DocumentsContract.EXTRA_LOADING, false)) {
                "The backup folder is still loading"
            }
            val found = ArrayList<Pair<String, Uri>>()
            while (it.moveToNext()) {
                val name = it.getString(1) ?: continue
                found += name to DocumentsContract.buildDocumentUriUsingTree(tree, it.getString(0))
            }
            found
        }
    }

    private fun createFile(tree: Uri, name: String): Uri? = runCatching {
        val parent = DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
        DocumentsContract.createDocument(appContext.contentResolver, parent, "application/json", name)
    }.getOrNull()

    companion object {
        const val FILE_NAME = "umbreon-backup.json"
        private const val TEMP_PREFIX = "umbreon-backup.partial"

        internal fun tempName(time: Long) = "$TEMP_PREFIX-$time.json"

        /** Matches this version's names and the single fixed name earlier builds used. */
        internal fun isTempName(name: String) = name.startsWith(TEMP_PREFIX) && name.endsWith(".json")

        /** The attempt's time, or 0 for the old fixed name, so newer copies sort first. */
        internal fun tempOrder(name: String): Long =
            name.removePrefix("$TEMP_PREFIX-").removeSuffix(".json").toLongOrNull() ?: 0L
        private const val KEY_FOLDER = "folder"
        private const val KEY_AUTO = "auto"
        private const val KEY_HELD = "held"
        private const val KEY_LAST = "last"
        private const val AUTO_DELAY_MS = 5_000L
    }
}
