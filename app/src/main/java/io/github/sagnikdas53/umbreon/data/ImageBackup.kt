package io.github.sagnikdas53.umbreon.data

import android.app.WallpaperManager
import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * A wallpaper set through Umbreon. Since Android 13 an app cannot read the wallpaper back from
 * the system, so Umbreon keeps its own copy of the picture it set; that copy is what the images
 * zip carries.
 */
object Wallpapers {

    private const val DIR = "wallpaper"
    private const val NAME = "wallpaper.img"
    /** Larger than any real photo; a guard against a provider that streams without end. */
    const val MAX_BYTES = 40L * 1024 * 1024

    fun saved(context: Context): File? = File(File(context.filesDir, DIR), NAME).takeIf { it.isFile }

    /** Copies the picture at [uri] and sets it as the home and lock screen wallpaper. */
    fun setFrom(context: Context, uri: Uri): Boolean = runCatching {
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readCapped(MAX_BYTES) } ?: return false
        setFrom(context, bytes)
    }.getOrDefault(false)

    fun setFrom(context: Context, bytes: ByteArray): Boolean = runCatching {
        // Only pictures: anything Android cannot decode is not stored or handed to the system.
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return false
        WallpaperManager.getInstance(context).setStream(
            ByteArrayInputStream(bytes), null, true,
            WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK,
        )
        // Only once the system took it does it replace the saved copy, written beside it and
        // renamed so a failure part-way never leaves a broken or wrong picture behind.
        val dir = File(context.filesDir, DIR).apply { mkdirs() }
        val staged = File(dir, "$NAME.tmp")
        staged.writeBytes(bytes)
        if (!staged.renameTo(File(dir, NAME))) staged.delete()
        true
    }.getOrDefault(false)
}

/**
 * The images that belong to the settings but are not settings: icons made from pictures and the
 * wallpaper set through Umbreon. They go in a zip of their own, exported on demand, so the
 * settings JSON stays small and readable.
 *
 * Layout: `manifest.json`, `icons/<name>.png`, `wallpaper/wallpaper.img`.
 */
object ImageBackup {

    private const val FORMAT = "umbreon-images"
    private const val VERSION = 1
    private const val ICONS = "icons/"
    private const val WALLPAPER = "wallpaper/wallpaper.img"
    private const val MAX_ENTRIES = 2000

    class Result(val icons: Int, val wallpaper: Boolean)

    fun export(context: Context, iconOverrides: Collection<String>, out: OutputStream): Result {
        val icons = CustomIcons.filesInUse(context, iconOverrides)
        val wallpaper = Wallpapers.saved(context)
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
            if (wallpaper != null) {
                zip.putNextEntry(ZipEntry(WALLPAPER))
                wallpaper.inputStream().use { it.copyTo(zip) }
                zip.closeEntry()
            }
        }
        return Result(icons.size, wallpaper != null)
    }

    /**
     * Restores what [input] holds. Entry names are only ever matched against the fixed layout
     * above, never used as paths, so a crafted zip cannot write outside Umbreon's own folders.
     * Returns null, having restored nothing, if this is not an Umbreon images zip.
     */
    fun import(context: Context, input: InputStream): Result? {
        var isOurs = false
        var icons = 0
        var wallpaper = false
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
                    name == WALLPAPER -> wallpaper = Wallpapers.setFrom(context, zip.readCapped(Wallpapers.MAX_BYTES))
                }
                zip.closeEntry()
            }
        }
        return if (isOurs) Result(icons, wallpaper) else null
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
