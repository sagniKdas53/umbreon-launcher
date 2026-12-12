package io.github.sagnikdas53.umbreon.data

import android.content.ComponentCallbacks2
import android.content.Context
import android.content.pm.LauncherApps
import android.content.pm.ShortcutInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.util.LruCache
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Everything that changes what an icon looks like, and therefore its cache identity. */
@Immutable
data class IconSpec(
    val sizePx: Int,
    val shape: IconShape,
    val themed: Boolean,
    val themeForeground: Int,
    val themeBackground: Int,
    /** Package of the icon pack in use, or null. */
    val iconPack: String? = null,
)

/**
 * Renders and caches app icons.
 *
 * Adaptive icons are drawn layer by layer so a user-chosen mask can replace the system one,
 * legacy icons are normalised onto a background of their own dominant colour, and work-profile
 * icons keep their badge. Results are cached in memory only; nothing is ever written to disk.
 */
class IconCache(context: Context, private val packs: IconPacks) {

    private val appContext = context.applicationContext
    private val launcherApps = appContext.getSystemService(LauncherApps::class.java)
    private val packageManager = appContext.packageManager
    private val densityDpi = appContext.resources.displayMetrics.densityDpi

    private val cache = object : LruCache<Key, ImageBitmap>(maxCacheBytes()) {
        override fun sizeOf(key: Key, value: ImageBitmap): Int =
            runCatching { value.asAndroidBitmap().byteCount }.getOrDefault(1)
    }

    fun peek(entry: AppEntry, spec: IconSpec): ImageBitmap? = cache.get(keyOf(entry, spec))

    suspend fun load(entry: AppEntry, spec: IconSpec): ImageBitmap {
        val key = keyOf(entry, spec)
        cache.get(key)?.let { return it }
        val rendered = withContext(Dispatchers.Default) { render(entry, spec) }
        cache.put(key, rendered)
        return rendered
    }

    suspend fun loadShortcut(shortcut: ShortcutInfo, sizePx: Int): ImageBitmap? =
        withContext(Dispatchers.Default) {
            val drawable = runCatching {
                launcherApps?.getShortcutIconDrawable(shortcut, densityDpi)
            }.getOrNull() ?: return@withContext null
            rasterize(drawable, sizePx).asImageBitmap()
        }

    /** Rasterises an arbitrary drawable, used for widget previews and shortcut icons. */
    fun bitmapOf(drawable: Drawable, sizePx: Int): ImageBitmap =
        rasterize(drawable, sizePx.coerceAtLeast(1)).asImageBitmap()

    /**
     * Bumped when icon artwork changes without any app's key changing (for example, picture
     * files restored from an images zip). Composables key on it so they redraw.
     */
    var revision by mutableIntStateOf(0)
        private set

    /** Drops every cached icon and tells displayed icons to render again. */
    fun invalidateAll() {
        cache.evictAll()
        revision++
    }

    fun onTrimMemory(level: Int) {
        when {
            level >= ComponentCallbacks2.TRIM_MEMORY_MODERATE -> cache.evictAll()
            level >= ComponentCallbacks2.TRIM_MEMORY_BACKGROUND -> cache.trimToSize(cache.size() / 2)
        }
    }

    private fun render(entry: AppEntry, spec: IconSpec): ImageBitmap {
        val size = spec.sizePx.coerceAtLeast(1)

        // An icon-pack drawable is already finished artwork: drawn as it is, never re-masked.
        val packed = packIcon(entry, spec)
        if (packed != null) return badged(entry, rasterize(packed, size), size)
        val raw = runCatching { entry.info.getIcon(densityDpi) }.getOrNull()
            ?: packageManager.defaultActivityIcon

        val source = applyThemedIcon(raw, spec)
        val mask = maskPath(spec.shape, size)

        val bitmap = when {
            source is AdaptiveIconDrawable && mask != null -> masked(size, mask) { canvas ->
                drawAdaptiveLayers(canvas, source, size)
            }
            source is AdaptiveIconDrawable -> rasterize(source, size)
            mask != null -> masked(size, mask) { canvas -> drawNormalizedLegacy(canvas, source, size) }
            else -> rasterize(source, size)
        }

        return badged(entry, bitmap, size)
    }

    private fun packIcon(entry: AppEntry, spec: IconSpec): Drawable? {
        entry.iconOverride?.takeIf(CustomIcons::isCustom)?.let { custom ->
            CustomIcons.drawable(appContext, custom)?.let { return it }
        }
        entry.iconOverride?.let(IconPacks::splitOverride)?.let { (pack, name) ->
            packs.drawable(pack, name, densityDpi)?.let { return it }
        }
        val pack = spec.iconPack ?: return null
        return runCatching { packs.iconFor(pack, entry.key, densityDpi) }.getOrNull()
    }

    /** Renders a picture-made icon for the customise dialog's preview, unmasked. */
    suspend fun loadCustomIcon(override: String, sizePx: Int): ImageBitmap? =
        withContext(Dispatchers.IO) {
            val drawable = CustomIcons.drawable(appContext, override) ?: return@withContext null
            rasterize(drawable, sizePx.coerceAtLeast(1)).asImageBitmap()
        }

    /** Renders one icon from a pack for the picker, unmasked. */
    suspend fun loadPackIcon(pack: String, name: String, sizePx: Int): ImageBitmap? =
        withContext(Dispatchers.Default) {
            val drawable = packs.drawable(pack, name, densityDpi) ?: return@withContext null
            rasterize(drawable, sizePx.coerceAtLeast(1)).asImageBitmap()
        }

    private fun badged(entry: AppEntry, bitmap: Bitmap, size: Int): ImageBitmap {
        if (!entry.isWork && !entry.isPrivate) return bitmap.asImageBitmap()

        val badged = runCatching {
            packageManager.getUserBadgedIcon(BitmapDrawable(appContext.resources, bitmap), entry.user)
        }.getOrNull() ?: return bitmap.asImageBitmap()
        return rasterize(badged, size).asImageBitmap()
    }

    /** Swaps in the monochrome layer so icons follow the system's themed-icon look. */
    private fun applyThemedIcon(drawable: Drawable, spec: IconSpec): Drawable {
        if (!spec.themed || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return drawable
        if (drawable !is AdaptiveIconDrawable) return drawable
        val monochrome = drawable.monochrome ?: return drawable
        val tinted = monochrome.mutate().apply { setTint(spec.themeForeground) }
        return AdaptiveIconDrawable(ColorDrawable(spec.themeBackground), tinted)
    }

    /**
     * Draws the background and foreground of an adaptive icon at their true 108/72 scale so the
     * caller can apply any mask it likes, instead of the one baked into the platform.
     */
    private fun drawAdaptiveLayers(canvas: Canvas, icon: AdaptiveIconDrawable, size: Int) {
        val inset = AdaptiveIconDrawable.getExtraInsetFraction()
        val layerSize = (size * (1f + 2f * inset)).toInt().coerceAtLeast(size)
        val offset = (layerSize - size) / 2f

        canvas.save()
        canvas.translate(-offset, -offset)
        icon.background?.let { layer ->
            layer.setBounds(0, 0, layerSize, layerSize)
            layer.draw(canvas)
        }
        icon.foreground?.let { layer ->
            layer.setBounds(0, 0, layerSize, layerSize)
            layer.draw(canvas)
        }
        canvas.restore()
    }

    /**
     * A legacy icon cannot simply be clipped -- a square one would lose its corners -- so it is
     * scaled down onto a plate of its own dominant colour and masked as a whole.
     */
    private fun drawNormalizedLegacy(canvas: Canvas, drawable: Drawable, size: Int) {
        val plate = rasterize(drawable, size)
        canvas.drawColor(dominantColor(plate))
        val scaled = (size * 0.68f).toInt().coerceAtLeast(1)
        val offset = (size - scaled) / 2
        drawable.setBounds(offset, offset, offset + scaled, offset + scaled)
        drawable.draw(canvas)
    }

    private fun masked(size: Int, mask: Path, draw: (Canvas) -> Unit): Bitmap {
        val content = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        draw(Canvas(content))

        val output = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK }
        canvas.drawPath(mask, paint)
        paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        canvas.drawBitmap(content, 0f, 0f, paint)
        content.recycle()
        return output
    }

    private fun rasterize(drawable: Drawable, size: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, size, size)
        drawable.draw(canvas)
        return bitmap
    }

    private fun maskPath(shape: IconShape, size: Int): Path? {
        val extent = size.toFloat()
        return when (shape) {
            IconShape.SYSTEM -> null
            IconShape.CIRCLE -> Path().apply {
                addCircle(extent / 2f, extent / 2f, extent / 2f, Path.Direction.CW)
            }
            IconShape.ROUNDED -> Path().apply {
                addRoundRect(RectF(0f, 0f, extent, extent), extent * 0.27f, extent * 0.27f, Path.Direction.CW)
            }
            IconShape.SQUARE -> Path().apply {
                addRoundRect(RectF(0f, 0f, extent, extent), extent * 0.06f, extent * 0.06f, Path.Direction.CW)
            }
        }
    }

    /** Average of the opaque pixels, used as the plate colour behind legacy icons. */
    private fun dominantColor(bitmap: Bitmap): Int {
        val sample = runCatching { Bitmap.createScaledBitmap(bitmap, 12, 12, true) }.getOrNull()
            ?: return Color.WHITE
        var red = 0L
        var green = 0L
        var blue = 0L
        var count = 0L
        val pixels = IntArray(sample.width * sample.height)
        sample.getPixels(pixels, 0, sample.width, 0, 0, sample.width, sample.height)
        for (pixel in pixels) {
            if (Color.alpha(pixel) < 128) continue
            red += Color.red(pixel)
            green += Color.green(pixel)
            blue += Color.blue(pixel)
            count++
        }
        if (sample !== bitmap) sample.recycle()
        if (count == 0L) return Color.WHITE
        return Color.rgb((red / count).toInt(), (green / count).toInt(), (blue / count).toInt())
    }

    /**
     * An app's version is part of its cache identity, so an update that swaps the icon without
     * changing the component name renders fresh artwork instead of serving the old bitmap until
     * the process or an icon setting changes. The superseded entry is evicted by the LRU.
     */
    private fun keyOf(entry: AppEntry, spec: IconSpec) = Key(entry.key, entry.version, spec, entry.iconOverride)

    private data class Key(val app: AppKey, val version: Int, val spec: IconSpec, val override: String?)

    private companion object {
        fun maxCacheBytes(): Int {
            val available = Runtime.getRuntime().maxMemory()
            return (available / 8).coerceIn(4L * 1024 * 1024, 48L * 1024 * 1024).toInt()
        }
    }
}
