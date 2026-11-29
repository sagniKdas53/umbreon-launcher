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
    private val prefs = appContext.getSharedPreferences("umbreon_backup", Context.MODE_PRIVATE)

    private val _folder = MutableStateFlow(prefs.getString(KEY_FOLDER, null)?.let(Uri::parse))
    val folder: StateFlow<Uri?> = _folder.asStateFlow()

    private val _auto = MutableStateFlow(prefs.getBoolean(KEY_AUTO, false))
    val auto: StateFlow<Boolean> = _auto.asStateFlow()

    private val _lastBackup = MutableStateFlow(prefs.getLong(KEY_LAST, 0L))
    val lastBackup: StateFlow<Long> = _lastBackup.asStateFlow()

    /** Keeps the backup file up to date while auto-backup is on. */
    @OptIn(FlowPreview::class)
    fun start(scope: CoroutineScope) {
        settings.state
            .drop(1)
            .debounce(AUTO_DELAY_MS)
            .onEach { if (_auto.value && _folder.value != null) withContext(Dispatchers.IO) { backupNow() } }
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
        prefs.edit().putString(KEY_FOLDER, uri.toString()).apply()
        _folder.value = uri
    }

    fun setAuto(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO, enabled).apply()
        _auto.value = enabled
    }

    /** Writes the backup file into the chosen folder. Blocking: call off the main thread. */
    fun backupNow(): Boolean {
        val tree = _folder.value ?: return false
        return runCatching {
            val file = findFile(tree) ?: createFile(tree) ?: error("Could not create the backup file")
            // "wt" truncates, so a shorter backup never leaves the tail of an older one behind.
            val stream = checkNotNull(appContext.contentResolver.openOutputStream(file, "wt"))
            stream.use { it.write(settings.exportJson().toByteArray()) }
            val now = System.currentTimeMillis()
            prefs.edit().putLong(KEY_LAST, now).apply()
            _lastBackup.value = now
        }.isSuccess
    }

    /** Reads the backup file from the chosen folder back in. Blocking: call off the main thread. */
    fun restoreFromFolder(): Boolean {
        val tree = _folder.value ?: return false
        val file = findFile(tree) ?: return false
        val text = runCatching {
            appContext.contentResolver.openInputStream(file)?.bufferedReader()?.use { it.readText() }
        }.getOrNull() ?: return false
        return settings.importJson(text)
    }

    private fun findFile(tree: Uri): Uri? {
        val parent = DocumentsContract.getTreeDocumentId(tree)
        val children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, parent)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
        )
        return runCatching {
            appContext.contentResolver.query(children, projection, null, null, null)?.use { cursor ->
                while (cursor.moveToNext()) {
                    if (cursor.getString(1) == FILE_NAME) {
                        return@use DocumentsContract.buildDocumentUriUsingTree(tree, cursor.getString(0))
                    }
                }
                null
            }
        }.getOrNull()
    }

    private fun createFile(tree: Uri): Uri? = runCatching {
        val parent = DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
        DocumentsContract.createDocument(appContext.contentResolver, parent, "application/json", FILE_NAME)
    }.getOrNull()

    companion object {
        const val FILE_NAME = "umbreon-backup.json"
        private const val KEY_FOLDER = "folder"
        private const val KEY_AUTO = "auto"
        private const val KEY_LAST = "last"
        private const val AUTO_DELAY_MS = 5_000L
    }
}
