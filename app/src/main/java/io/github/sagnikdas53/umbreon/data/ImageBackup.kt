package io.github.sagnikdas53.umbreon.data

import android.content.Context
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * The images that belong to the settings but are not settings: icons made from pictures. They go
 * in a zip of their own, exported on demand, so the settings JSON stays small and readable.
 *
 * Layout: `manifest.json`, `icons/<name>.png`.
 */
object ImageBackup {

    private const val FORMAT = "umbreon-images"
    private const val VERSION = 1
    private const val ICONS = "icons/"
    private const val MAX_ENTRIES = 2000

    class Result(val icons: Int)

    fun export(context: Context, iconOverrides: Collection<String>, out: OutputStream): Result {
        val icons = CustomIcons.filesInUse(context, iconOverrides)
        ZipOutputStream(out.buffered()).use { zip ->
            zip.putNextEntry(ZipEntry("manifest.json"))
            zip.write(
                JSONObject()
                    .put("format", FORMAT)
                    .put("version", VERSION)
                    .put("exportedAt", System.currentTimeMillis())
                    .toString(2).toByteArray(),
            )
            zip.closeEntry()
            for ((name, file) in icons) {
                zip.putNextEntry(ZipEntry(ICONS + name))
                file.inputStream().use { it.copyTo(zip) }
                zip.closeEntry()
            }
        }
        return Result(icons.size)
    }

    /**
     * Restores what [input] holds. Entry names are only ever matched against the fixed layout
     * above, never used as paths, so a crafted zip cannot write outside Umbreon's own folders.
     * Returns null, having restored nothing, if this is not an Umbreon images zip.
     */
    fun import(context: Context, input: InputStream): Result? {
        var isOurs = false
        var icons = 0
        var entries = 0
        ZipInputStream(input.buffered()).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                if (++entries > MAX_ENTRIES) break
                val name = entry.name
                if (entry.isDirectory) continue
                // The manifest is written first; until it has been read and matches, nothing in
                // the zip is restored, so a stranger zip changes nothing on the device.
                if (!isOurs) {
                    if (name != "manifest.json") return null
                    val json = runCatching { JSONObject(String(zip.readCapped(64 * 1024))) }.getOrNull()
                    if (json?.optString("format") != FORMAT) return null
                    isOurs = true
                    continue
                }
                when {
                    name.startsWith(ICONS) -> {
                        val bytes = zip.readCapped(CustomIcons.MAX_ICON_BYTES.toLong())
                        if (CustomIcons.restore(context, name.removePrefix(ICONS), bytes)) icons++
                    }
                }
                zip.closeEntry()
            }
        }
        return if (isOurs) Result(icons) else null
    }
}

/** Reads at most [max] bytes; past that the data is cut off, which then fails validation. */
internal fun InputStream.readCapped(max: Long): ByteArray {
    val out = ByteArrayOutputStream()
    val buffer = ByteArray(16 * 1024)
    var total = 0L
    while (total <= max) {
        val read = read(buffer)
        if (read < 0) break
        out.write(buffer, 0, read)
        total += read
    }
    return out.toByteArray()
}
