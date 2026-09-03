package io.github.sagnikdas53.umbreon.data

import android.content.ComponentName
import android.content.pm.LauncherActivityInfo
import android.os.UserHandle
import androidx.compose.runtime.Immutable

/**
 * Stable identity of a launchable activity, including which profile it belongs to.
 * The user is stored as its serial number so it can be persisted and resolved again later.
 */
@Immutable
data class AppKey(
    val packageName: String,
    val className: String,
    val userSerial: Long,
) {
    fun serialize(): String = "$packageName/$className/$userSerial"

    companion object {
        fun deserialize(value: String): AppKey? {
            val parts = value.split('/')
            if (parts.size != 3) return null
            val serial = parts[2].toLongOrNull() ?: return null
            return AppKey(parts[0], parts[1], serial)
        }
    }
}

/** A single entry in the app drawer. Equality is identity-based so list diffing stays cheap. */
@Immutable
class AppEntry(
    val key: AppKey,
    val label: String,
    val user: UserHandle,
    val isWork: Boolean,
    val info: LauncherActivityInfo,
) {
    val componentName: ComponentName get() = info.componentName
    val packageName: String get() = key.packageName

    override fun equals(other: Any?): Boolean = other is AppEntry && other.key == key
    override fun hashCode(): Int = key.hashCode()
    override fun toString(): String = "AppEntry(${key.serialize()}, $label)"
}
