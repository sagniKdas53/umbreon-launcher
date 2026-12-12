package io.github.sagnikdas53.umbreon.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.media.ExifInterface
import android.net.Uri
import android.util.Base64
import java.io.File
import java.util.UUID

/**
 * Icons the person made from a picture on their phone. Each is cropped to a square, scaled to a
 * size that stays sharp on any screen, and kept as a small PNG in the app's private storage, so
 * the picture itself is never needed again. An icon override of `image:<file>` points at one;
 * pack icons use `pack/drawable` instead, so the two can never be confused.
 */
object CustomIcons {

    private const val PREFIX = "image:"
    private const val DIR = "custom_icons"
    private const val SIZE_PX = 256
    private val NAME = Regex("[0-9a-f-]{36}\\.png")
    /** A 256 px PNG is far smaller than this; anything bigger was not written by Umbreon. */
    private const val MAX_BACKUP_CHARS = 1_000_000
    private const val PRUNE_GRACE_MS = 60 * 60 * 1000L

    fun isCustom(override: String?): Boolean = override?.startsWith(PREFIX) == true

    private fun file(context: Context, override: String): File? {
        val name = override.removePrefix(PREFIX)
        // Only names this class wrote: no paths, nothing outside its own folder.
        if (name.isEmpty() || name.contains('/') || name.contains("..")) return null
        return File(File(context.filesDir, DIR), name)
    }

    /** Reads, crops and stores the picture at [uri]. Returns the override value, or null if it could not be read. */
    fun save(context: Context, uri: Uri): String? = runCatching {
        val resolver = context.contentResolver
        // Read the size first, then decode only as large as needed: phone photos are huge.
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (minOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= SIZE_PX) sample *= 2
        val decoded = resolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
        } ?: return null
        val side = minOf(decoded.width, decoded.height)
        // Photos often store their rotation in EXIF instead of in the pixels. The centre square of
        // a turned picture is the turned centre square, so turning the crop is enough.
        val orientation = resolver.openInputStream(uri)?.use {
            runCatching { ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL) }.getOrNull()
        } ?: ExifInterface.ORIENTATION_NORMAL
        val square = Bitmap.createBitmap(
            decoded, (decoded.width - side) / 2, (decoded.height - side) / 2, side, side, orientationMatrix(orientation), true,
        )
        val scaled = Bitmap.createScaledBitmap(square, SIZE_PX, SIZE_PX, true)
        val dir = File(context.filesDir, DIR).apply { mkdirs() }
        val name = UUID.randomUUID().toString() + ".png"
        synchronized(this) { File(dir, name).outputStream().use { scaled.compress(Bitmap.CompressFormat.PNG, 100, it) } }
        PREFIX + name
    }.getOrNull()

    private fun orientationMatrix(orientation: Int) = Matrix().apply {
        when (orientation) {
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> postScale(-1f, 1f)
            ExifInterface.ORIENTATION_ROTATE_180 -> postRotate(180f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> { postRotate(90f); postScale(-1f, 1f) }
            ExifInterface.ORIENTATION_ROTATE_90 -> postRotate(90f)
            ExifInterface.ORIENTATION_TRANSVERSE -> { postRotate(270f); postScale(-1f, 1f) }
            ExifInterface.ORIENTATION_ROTATE_270 -> postRotate(270f)
        }
    }

    fun drawable(context: Context, override: String): Drawable? {
        val file = file(context, override)?.takeIf { it.isFile } ?: return null
        val bitmap = BitmapFactory.decodeFile(file.path) ?: return null
        return BitmapDrawable(context.resources, bitmap)
    }

    /** The stored pictures that [overrides] use, as file name to Base64 PNG, for a backup file. */
    fun export(context: Context, overrides: Collection<String>): Map<String, String> =
        overrides.filter(::isCustom).distinct().mapNotNull { override ->
            val file = file(context, override)?.takeIf { it.isFile } ?: return@mapNotNull null
            override.removePrefix(PREFIX) to Base64.encodeToString(file.readBytes(), Base64.NO_WRAP)
        }.toMap()

    /**
     * Writes a picture from a backup file back to storage. Only names this class makes and data
     * that really is a picture are accepted, so a hand-edited file cannot drop anything else here.
     */
    fun restore(context: Context, name: String, base64: String): Boolean = runCatching {
        if (!NAME.matches(name) || base64.length > MAX_BACKUP_CHARS) return false
        val bytes = Base64.decode(base64, Base64.DEFAULT)
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth !in 1..SIZE_PX || bounds.outHeight !in 1..SIZE_PX) return false
        val dir = File(context.filesDir, DIR).apply { mkdirs() }
        synchronized(this) { File(dir, name).writeBytes(bytes) }
        true
    }.getOrDefault(false)

    /**
     * Deletes stored pictures no app uses any more. [inUse] is read when the files are checked, not
     * before, and pictures younger than an hour are left alone: one may be waiting in an open
     * customise dialog or have just been restored, with settings not yet pointing at it.
     */
    fun prune(context: Context, inUse: () -> Collection<String>) = synchronized(this) {
        val keep = inUse().filter(::isCustom).map { it.removePrefix(PREFIX) }.toSet()
        val cutoff = System.currentTimeMillis() - PRUNE_GRACE_MS
        File(context.filesDir, DIR).listFiles()?.forEach {
            if (it.name !in keep && it.lastModified() < cutoff) it.delete()
        }
    }
}
