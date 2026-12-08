package io.github.sagnikdas53.umbreon.data

import android.content.ComponentName
import android.content.pm.LauncherActivityInfo
import android.os.UserHandle
import androidx.compose.runtime.Immutable

/**
 * Stable identity of a launchable activity, including which profile it belongs to.
 * The user is stored as its serial number so it can be persisted and resolved again later.
 *
 * That serial is stable on this device but assigned by whichever device created the profile, so a
 * key is only portable as far as the profile is. Personal entries survive a backup restore or a
 * JSON import because the primary user is serial 0 everywhere; a work-profile entry whose serial
 * differs on the destination will not match any installed app and is dropped rather than resolved
 * to a same-numbered profile that may be something else entirely. See "Known limitations" in the
 * README -- carrying these across devices needs a portable profile identity, not a serial.
 */
@Immutable
data class AppKey(
    val packageName: String,
    val className: String,
    val userSerial: Long,
) {
    /** Built once, since hidden and pinned lookups compare it for every app on every change. */
    private val serialized: String = "$packageName/$className/$userSerial"

    fun serialize(): String = serialized

    companion object {
        fun deserialize(value: String): AppKey? {
            val parts = value.split('/')
            if (parts.size != 3) return null
            val serial = parts[2].toLongOrNull() ?: return null
            return AppKey(parts[0], parts[1], serial)
        }
    }
}

/**
 * A single entry in the app drawer.
 *
 * Equality covers the key, the label, and [version] rather than the whole [LauncherActivityInfo],
 * which has no useful equality of its own. That keeps list diffing cheap while still letting a
 * reloaded list compare unequal to the old one: a renamed app, a locale change, or an update that
 * only swaps the icon all bump one of the three, so the drawer's `StateFlow` emits instead of
 * conflating the new list away and leaving stale labels and artwork on screen.
 */
@Immutable
class AppEntry(
    val key: AppKey,
    val label: String,
    val user: UserHandle,
    val isWork: Boolean,
    val info: LauncherActivityInfo,
    /** Bumped by [AppRepository] whenever the system reports this package changed. */
    val version: Int = 0,
    /** `packPackage/drawableName` chosen for this app, or null. */
    val iconOverride: String? = null,
    /** The label the app itself reports, before any rename. */
    val originalLabel: String = label,
    /** Lives in Android 15's Private Space; only listed while that space is unlocked. */
    val isPrivate: Boolean = false,
) {
    /** A copy with the person's rename and icon choice applied. */
    fun withOverrides(label: String?, icon: String?): AppEntry =
        if (label == null && icon == iconOverride && this.label == originalLabel) this
        else AppEntry(key, label ?: originalLabel, user, isWork, info, version, icon, originalLabel, isPrivate)

    val componentName: ComponentName get() = info.componentName
    val packageName: String get() = key.packageName

    /** Normalised search keys, computed once per entry rather than on every keystroke. */
    val searchKey: AppSearch.Prepared by lazy(LazyThreadSafetyMode.PUBLICATION) {
        // A renamed app is still found by the name it shipped with, through the package tier.
        AppSearch.Prepared(label, if (label == originalLabel) key.packageName else "$originalLabel ${key.packageName}")
    }

    override fun equals(other: Any?): Boolean =
        other is AppEntry && other.key == key && other.label == label && other.version == version &&
            other.iconOverride == iconOverride

    override fun hashCode(): Int = ((key.hashCode() * 31 + label.hashCode()) * 31 + version) * 31 +
        iconOverride.hashCode()
    override fun toString(): String = "AppEntry(${key.serialize()}, $label, v$version)"
}
