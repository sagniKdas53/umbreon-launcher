package io.github.sagnikdas53.umbreon.data

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Resources
import android.graphics.drawable.Drawable
import android.util.Xml
import androidx.compose.runtime.Immutable
import org.xmlpull.v1.XmlPullParser
import java.util.concurrent.ConcurrentHashMap

/** An installed third-party icon pack. */
@Immutable
data class IconPackInfo(val packageName: String, val label: String)

/**
 * Reads ADW/Nova-style icon packs: an `appfilter.xml` mapping `ComponentInfo{pkg/cls}` to a
 * drawable name, and optionally `drawable.xml` listing every icon for the picker.
 *
 * Packs are found through a handful of well-known intent actions declared in `<queries>`, so no
 * QUERY_ALL_PACKAGES is needed. Parsed packs are cached in memory only.
 */
class IconPacks(context: Context) {

    private val appContext = context.applicationContext
    private val packageManager = appContext.packageManager
    private val loaded = ConcurrentHashMap<String, Pack>()

    /** Every installed app that declares itself an icon pack, sorted by name. */
    fun installed(): List<IconPackInfo> {
        val seen = LinkedHashMap<String, IconPackInfo>()
        for (action in PACK_ACTIONS) {
            val matches = runCatching {
                packageManager.queryIntentActivities(Intent(action), PackageManager.GET_META_DATA)
            }.getOrNull().orEmpty()
            for (match in matches) {
                val packageName = match.activityInfo?.packageName ?: continue
                if (packageName in seen) continue
                val label = runCatching {
                    packageManager.getApplicationLabel(packageManager.getApplicationInfo(packageName, 0)).toString()
                }.getOrDefault(packageName)
                seen[packageName] = IconPackInfo(packageName, label)
            }
        }
        return seen.values.sortedBy { it.label.lowercase() }
    }

    /** The pack's drawable for [key]'s component, or null if the pack has none for it. */
    fun iconFor(packPackage: String, key: AppKey, densityDpi: Int): Drawable? {
        val pack = pack(packPackage) ?: return null
        val name = pack.mapping["${key.packageName}/${key.className}"] ?: return null
        return drawable(pack, name, densityDpi)
    }

    /** A named drawable from a pack, used for per-app overrides. */
    fun drawable(packPackage: String, name: String, densityDpi: Int): Drawable? {
        val pack = pack(packPackage) ?: return null
        return drawable(pack, name, densityDpi)
    }

    /** Every icon name a pack offers, for the picker. */
    fun iconNames(packPackage: String): List<String> = pack(packPackage)?.allNames.orEmpty()

    /** Drops a pack that was updated or removed. True if it had been loaded. */
    fun forget(packPackage: String): Boolean = loaded.remove(packPackage) != null

    @SuppressLint("DiscouragedApi")
    private fun drawable(pack: Pack, name: String, densityDpi: Int): Drawable? {
        val id = pack.resources.getIdentifier(name, "drawable", pack.packageName)
        if (id == 0) return null
        return runCatching { pack.resources.getDrawableForDensity(id, densityDpi, null) }.getOrNull()
    }

    private fun pack(packageName: String): Pack? {
        loaded[packageName]?.let { return it }
        val resources = runCatching { packageManager.getResourcesForApplication(packageName) }.getOrNull()
            ?: return null
        val mapping = parse(resources, packageName, "appfilter") { parser ->
            if (parser.name != "item") return@parse null
            val component = parser.getAttributeValue(null, "component") ?: return@parse null
            val drawable = parser.getAttributeValue(null, "drawable") ?: return@parse null
            parseComponent(component)?.let { it to drawable }
        }.toMap()
        val listed = parse(resources, packageName, "drawable") { parser ->
            if (parser.name != "item") return@parse null
            parser.getAttributeValue(null, "drawable")?.let { it to it }
        }.map { it.first }
        val names = (listed.ifEmpty { mapping.values.toList() }).distinct().sorted()
        return Pack(packageName, resources, mapping, names).also { loaded[packageName] = it }
    }

    @SuppressLint("DiscouragedApi")
    private fun <T> parse(
        resources: Resources,
        packageName: String,
        file: String,
        read: (XmlPullParser) -> T?,
    ): List<T> {
        val results = ArrayList<T>()
        val parser: XmlPullParser? = run {
            val id = resources.getIdentifier(file, "xml", packageName)
            if (id != 0) return@run runCatching { resources.getXml(id) }.getOrNull()
            runCatching {
                Xml.newPullParser().apply { setInput(resources.assets.open("$file.xml"), null) }
            }.getOrNull()
        }
        parser ?: return results
        runCatching {
            var event = parser.eventType
            while (event != XmlPullParser.END_DOCUMENT) {
                if (event == XmlPullParser.START_TAG) read(parser)?.let(results::add)
                event = parser.next()
            }
        }
        return results
    }

    private class Pack(
        val packageName: String,
        val resources: Resources,
        val mapping: Map<String, String>,
        val allNames: List<String>,
    )

    companion object {
        /** Intent actions icon packs use to advertise themselves. Mirrored in the manifest's queries. */
        val PACK_ACTIONS = listOf(
            "org.adw.launcher.THEMES",
            "org.adw.launcher.icons.ACTION_PICK_ICON",
            "com.novalauncher.THEME",
            "com.gau.go.launcherex.theme",
            "com.anddoes.launcher.THEME",
            "com.teslacoilsw.launcher.THEME",
        )

        /** `ComponentInfo{com.example/com.example.Main}` -> `com.example/com.example.Main`. */
        fun parseComponent(value: String): String? {
            val inner = value.substringAfter('{', "").substringBefore('}', "")
            val pkg = inner.substringBefore('/', "")
            var cls = inner.substringAfter('/', "")
            if (pkg.isEmpty() || cls.isEmpty()) return null
            if (cls.startsWith('.')) cls = pkg + cls
            return "$pkg/$cls"
        }

        /** Override values are `packPackage/drawableName`. */
        fun splitOverride(value: String): Pair<String, String>? {
            val pkg = value.substringBefore('/', "")
            val name = value.substringAfter('/', "")
            return if (pkg.isEmpty() || name.isEmpty()) null else pkg to name
        }
    }
}
