package io.github.sagnikdas53.umbreon.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * On-device launch counts behind "frequently used". Only written while the person has turned
 * usage tracking on, kept in its own file so backups and exports never include it, and cleared in
 * one call. Nothing here is logged or sent anywhere.
 *
 * Each app's score decays by half every [HALF_LIFE_DAYS], so an app used heavily months ago does
 * not stay on top forever.
 */
class UsageStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)

    /** Raw score and last-update time per app, as stored. */
    private val entries = HashMap(read())

    private val _scores = MutableStateFlow(decayAll(entries, System.currentTimeMillis()))

    /** Every app's score decayed to the same moment, so they compare fairly. */
    val scores: StateFlow<Map<String, Double>> = _scores.asStateFlow()

    @Synchronized
    fun recordLaunch(key: AppKey, now: Long = System.currentTimeMillis()) {
        val id = key.serialize()
        val score = decayed(entries[id], now) + 1.0
        entries[id] = score to now
        prefs.edit().putString(id, "$score:$now").apply()
        _scores.value = decayAll(entries, now)
    }

    @Synchronized
    fun clear() {
        // Nothing stored means nothing to erase: skip the disk write on every cold start.
        if (entries.isEmpty()) return
        entries.clear()
        prefs.edit().clear().apply()
        _scores.value = emptyMap()
    }

    private fun read(): Map<String, Pair<Double, Long>> =
        prefs.all.mapNotNull { (key, value) ->
            (value as? String)?.let(::parse)?.let { key to it }
        }.toMap()

    companion object {
        private const val FILE_NAME = "umbreon_usage"
        private const val HALF_LIFE_DAYS = 14.0
        private const val DAY_MS = 86_400_000.0

        internal fun parse(value: String): Pair<Double, Long>? {
            val parts = value.split(':')
            if (parts.size != 2) return null
            val score = parts[0].toDoubleOrNull() ?: return null
            val time = parts[1].toLongOrNull() ?: return null
            return score to time
        }

        internal fun decayAll(entries: Map<String, Pair<Double, Long>>, now: Long): Map<String, Double> =
            entries.mapValues { decayed(it.value, now) }

        internal fun decayed(entry: Pair<Double, Long>?, now: Long): Double {
            entry ?: return 0.0
            val days = ((now - entry.second).coerceAtLeast(0)) / DAY_MS
            return entry.first * Math.pow(0.5, days / HALF_LIFE_DAYS)
        }

        /** The [limit] apps with the highest scores, best first. */
        fun <T> top(items: List<T>, scores: Map<String, Double>, limit: Int, idOf: (T) -> String): List<T> {
            if (scores.isEmpty() || limit <= 0) return emptyList()
            return items.asSequence()
                .mapNotNull { item -> scores[idOf(item)]?.takeIf { it > 0.05 }?.let { item to it } }
                .sortedByDescending { it.second }
                .take(limit)
                .map { it.first }
                .toList()
        }
    }
}

/**
 * Which recently installed apps have been opened, so the drawer's "new" marker goes away after
 * the first launch. Entries older than [NEW_FOR_MS] are dropped. Device-only, never exported.
 */
class SeenStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("umbreon_seen", Context.MODE_PRIVATE)
    private val _opened = MutableStateFlow(read())
    val opened: StateFlow<Set<String>> = _opened.asStateFlow()

    fun markOpened(key: AppKey, now: Long = System.currentTimeMillis()) {
        val id = key.serialize()
        prefs.edit().putLong(id, now).apply()
        _opened.value = _opened.value + id
    }

    private fun read(): Set<String> {
        val cutoff = System.currentTimeMillis() - NEW_FOR_MS
        val stale = prefs.all.filter { (it.value as? Long ?: 0L) < cutoff }.keys
        if (stale.isNotEmpty()) prefs.edit().apply { stale.forEach(::remove) }.apply()
        return prefs.all.keys - stale
    }

    companion object {
        const val NEW_FOR_MS = 3L * 86_400_000L
    }
}
