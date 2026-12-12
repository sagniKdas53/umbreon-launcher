package io.github.sagnikdas53.umbreon.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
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
        val square = Bitmap.createBitmap(decoded, (decoded.width - side) / 2, (decoded.height - side) / 2, side, side)
        val scaled = Bitmap.createScaledBitmap(square, SIZE_PX, SIZE_PX, true)
        val dir = File(context.filesDir, DIR).apply { mkdirs() }
        val name = UUID.randomUUID().toString() + ".png"
        File(dir, name).outputStream().use { scaled.compress(Bitmap.CompressFormat.PNG, 100, it) }
        PREFIX + name
    }.getOrNull()

    fun drawable(context: Context, override: String): Drawable? {
        val file = file(context, override)?.takeIf { it.isFile } ?: return null
        val bitmap = BitmapFactory.decodeFile(file.path) ?: return null
        return BitmapDrawable(context.resources, bitmap)
    }

    /** Deletes stored pictures no app uses any more. */
    fun prune(context: Context, inUse: Collection<String>) {
        val keep = inUse.filter(::isCustom).map { it.removePrefix(PREFIX) }.toSet()
        File(context.filesDir, DIR).listFiles()?.forEach { if (it.name !in keep) it.delete() }
    }
}
