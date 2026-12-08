package io.github.sagnikdas53.umbreon.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import android.provider.Settings
import androidx.compose.runtime.Immutable

/** A system settings page reachable from search. */
@Immutable
data class SettingsShortcut(val title: String, val action: String) {
    internal val key = AppSearch.Prepared(title)
}

/** A contact matched on this device. Held in memory while it is on screen, never stored. */
@Immutable
data class ContactMatch(val id: Long, val lookupKey: String, val name: String) {
    val uri: Uri get() = ContactsContract.Contacts.getLookupUri(id, lookupKey)
}

/** Everything the drawer can show above the app results for one query. */
@Immutable
data class SearchExtras(
    val calculation: String? = null,
    /** The typed text as a phone number, offered to the dialer. */
    val dial: String? = null,
    val settings: List<SettingsShortcut> = emptyList(),
    val contacts: List<ContactMatch> = emptyList(),
    /** The query these results were computed for; they lag the field while debounced. */
    val query: String = "",
) {
    val isEmpty: Boolean get() = calculation == null && dial == null && settings.isEmpty() && contacts.isEmpty()

    companion object {
        val NONE = SearchExtras()
    }
}

/**
 * System settings pages, searched by title and a few synonyms. A static table: no permission and
 * no package query is needed, and an action a device does not have just shows a toast when used.
 */
object SystemSettingsSearch {

    private val entries: List<Pair<SettingsShortcut, List<AppSearch.Prepared>>> = listOf(
        entry("Wi-Fi", Settings.ACTION_WIFI_SETTINGS, "wifi", "wireless", "network"),
        entry("Bluetooth", Settings.ACTION_BLUETOOTH_SETTINGS, "pair"),
        entry("Mobile data", Settings.ACTION_DATA_ROAMING_SETTINGS, "cellular", "sim", "roaming"),
        entry("Airplane mode", Settings.ACTION_AIRPLANE_MODE_SETTINGS, "flight"),
        entry("Hotspot and tethering", "android.settings.TETHER_SETTINGS", "tether"),
        entry("VPN", Settings.ACTION_VPN_SETTINGS),
        entry("NFC", Settings.ACTION_NFC_SETTINGS, "tap to pay"),
        entry("Display", Settings.ACTION_DISPLAY_SETTINGS, "brightness", "screen", "dark theme"),
        entry("Sound", Settings.ACTION_SOUND_SETTINGS, "volume", "ringtone", "vibrate"),
        entry("Do not disturb", "android.settings.ZEN_MODE_SETTINGS", "dnd", "silence"),
        entry("Notifications", "android.settings.NOTIFICATION_SETTINGS"),
        entry("Battery", Settings.ACTION_BATTERY_SAVER_SETTINGS, "power", "battery saver"),
        entry("Storage", Settings.ACTION_INTERNAL_STORAGE_SETTINGS, "space", "disk"),
        entry("Apps", Settings.ACTION_APPLICATION_SETTINGS, "applications", "manage apps"),
        entry("Default apps", Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS, "default home"),
        entry("Location", Settings.ACTION_LOCATION_SOURCE_SETTINGS, "gps"),
        entry("Security", Settings.ACTION_SECURITY_SETTINGS, "lock screen", "fingerprint", "password"),
        entry("Privacy", Settings.ACTION_PRIVACY_SETTINGS, "permissions"),
        entry("Accounts", Settings.ACTION_SYNC_SETTINGS, "sync"),
        entry("Accessibility", Settings.ACTION_ACCESSIBILITY_SETTINGS),
        entry("Language", Settings.ACTION_LOCALE_SETTINGS, "locale"),
        entry("Keyboard", Settings.ACTION_INPUT_METHOD_SETTINGS, "input method"),
        entry("Date and time", Settings.ACTION_DATE_SETTINGS, "clock", "timezone"),
        entry("Developer options", Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS, "usb debugging"),
        entry("About phone", Settings.ACTION_DEVICE_INFO_SETTINGS, "device info", "android version"),
        entry("Settings", Settings.ACTION_SETTINGS, "system settings"),
    )

    private fun entry(title: String, action: String, vararg synonyms: String) =
        SettingsShortcut(title, action) to synonyms.map { AppSearch.Prepared(it) }

    /** Best matches for an already-normalised [query], at most [limit]. */
    fun search(query: String, limit: Int = 3): List<SettingsShortcut> {
        if (query.length < 2) return emptyList()
        return entries.asSequence()
            .map { (shortcut, synonyms) ->
                val best = (listOf(shortcut.key) + synonyms).maxOf { AppSearch.score(it, query) }
                shortcut to best
            }
            // Only whole-name, word-start and initials matches: anything looser is noise here, for
            // example "cal" finding Language through the middle of "locale" ahead of Calendar.
            .filter { it.second >= 7_000 }
            .sortedByDescending { it.second }
            .take(limit)
            .map { it.first }
            .toList()
    }
}

/**
 * Recognises a typed phone number, so search can hand it to the dialer. Opening the dialer with a
 * number filled in needs no permission; the person still presses call there.
 */
object PhoneNumbers {

    private val allowed = Regex("""^\+?\(?[0-9][0-9 ()\-.]*[0-9#]$|^[*#][0-9*#]+#$""")

    /** [rawQuery] as something to dial, or null if it does not look like a number. */
    fun parse(rawQuery: String): String? {
        val query = rawQuery.trim()
        if (!allowed.matches(query)) return null
        // Bare sums such as "1-4" are the calculator's; a number needs a few digits. Service
        // codes such as *#06# are unambiguous and may be shorter.
        val service = query.first() == '*' || query.first() == '#'
        if (query.count { it.isDigit() } < (if (service) 1 else 3)) return null
        if (query.count { it == '(' } != query.count { it == ')' }) return null
        return query
    }
}

/** Contact lookup through the system provider, only while the person has allowed it. */
object ContactsSearch {

    fun isPermitted(context: Context): Boolean =
        context.checkSelfPermission(Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED

    fun search(context: Context, rawQuery: String, limit: Int = 4): List<ContactMatch> {
        val query = rawQuery.trim()
        if (query.length < 2 || !isPermitted(context)) return emptyList()
        val uri = Uri.withAppendedPath(ContactsContract.Contacts.CONTENT_FILTER_URI, Uri.encode(query))
        val projection = arrayOf(
            ContactsContract.Contacts._ID,
            ContactsContract.Contacts.LOOKUP_KEY,
            ContactsContract.Contacts.DISPLAY_NAME_PRIMARY,
        )
        return runCatching {
            context.contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
                val results = ArrayList<ContactMatch>(limit)
                while (results.size < limit && cursor.moveToNext()) {
                    val name = cursor.getString(2) ?: continue
                    results += ContactMatch(cursor.getLong(0), cursor.getString(1) ?: continue, name)
                }
                results
            }.orEmpty()
        }.getOrDefault(emptyList())
    }

    /**
     * The number one tap on a contact should call: the default number if the person set one,
     * otherwise the only number the contact has. Null when there is none, or several and no
     * default, so the caller can open the contact instead of guessing. Read only on that tap.
     */
    fun numberToCall(context: Context, contactId: Long): String? {
        if (!isPermitted(context)) return null
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.NUMBER,
            ContactsContract.CommonDataKinds.Phone.NORMALIZED_NUMBER,
            ContactsContract.CommonDataKinds.Phone.IS_SUPER_PRIMARY,
        )
        return runCatching {
            context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                projection,
                "${ContactsContract.CommonDataKinds.Phone.CONTACT_ID} = ?",
                arrayOf(contactId.toString()),
                null,
            )?.use { cursor ->
                val numbers = ArrayList<PhoneNumber>()
                while (cursor.moveToNext()) {
                    val number = cursor.getString(0)?.takeIf { it.isNotBlank() } ?: continue
                    numbers += PhoneNumber(number, cursor.getString(1), cursor.getInt(2) != 0)
                }
                pickNumber(numbers)
            }
        }.getOrNull()
    }

    internal class PhoneNumber(val number: String, val normalized: String?, val isDefault: Boolean)

    /** See [numberToCall]. The same number saved twice (synced accounts) counts once. */
    internal fun pickNumber(numbers: List<PhoneNumber>): String? {
        numbers.firstOrNull { it.isDefault }?.let { return it.number }
        val distinct = numbers.distinctBy { it.normalized ?: it.number.filter { c -> c.isDigit() || c == '+' } }
        return distinct.singleOrNull()?.number
    }
}
