package io.github.sagnikdas53.umbreon.data

import java.text.Normalizer
import java.util.Locale

/**
 * Ranking for the drawer's search box. Pure Kotlin with no Android dependencies so it can be
 * unit tested, and cheap enough to run over every app on every keystroke.
 *
 * Higher scores rank first. [NO_MATCH] means the candidate should be dropped.
 */
object AppSearch {

    const val NO_MATCH = -1

    private val diacritics = Regex("\\p{Mn}+")
    private val separators = Regex("[\\s._\\-/&:+]+")

    /**
     * Lower-cases and strips accents so "Pokédex" is reachable by typing "pokedex".
     *
     * Case folding is locale-invariant on purpose. Display casing would break search on devices
     * set to Turkish, where "Instagram" lower-cases to a dotless "ı" that no typed "i" matches.
     */
    fun normalize(text: String): String =
        diacritics.replace(Normalizer.normalize(text, Normalizer.Form.NFD), "")
            .lowercase(Locale.ROOT)
            .trim()

    /**
     * A label with everything [score] needs worked out in advance. Ranking calls [score] for every
     * app on every keystroke, so the normalisation, word split and initials are done once per app.
     */
    class Prepared(val label: String, packageName: String = "") {
        val normalized: String = normalize(label)
        val words: List<String> = normalized.split(separators).filter { it.isNotEmpty() }
        val initials: String =
            if (words.size > 1) words.joinToString("") { it.first().toString() } else ""
        val normalizedPackage: String = if (packageName.isEmpty()) "" else normalize(packageName)
    }

    /**
     * Scores [label] against an already-normalized [query].
     *
     * The tiers, best first: exact title, title prefix, word prefix, initials ("gm" -> Google
     * Maps), substring, then a loose subsequence so typos and skipped letters still land.
     */
    fun score(label: String, query: String, packageName: String = ""): Int =
        score(Prepared(label, packageName), query)

    /**
     * Whether [prepared] matches [rawQuery] by the start of its name or of one of its words, the
     * matches strong enough to put an app above settings pages and contacts. Initials, substrings
     * and loose matches are not. A single letter is too little to go on.
     */
    fun isStrongMatch(prepared: Prepared?, rawQuery: String): Boolean {
        if (prepared == null) return false
        val query = normalize(rawQuery)
        return query.length >= 2 && score(prepared, query) >= STRONG_MATCH
    }

    /** The lowest word-prefix score: [score] takes at most 500 off 8,000 for a longer name. */
    private const val STRONG_MATCH = 7_500

    fun score(prepared: Prepared, query: String): Int {
        if (query.isEmpty()) return 0
        val target = prepared.normalized
        if (target.isEmpty()) return NO_MATCH

        if (target == query) return 10_000
        if (target.startsWith(query)) return 9_000 - (target.length - query.length).coerceAtMost(500)

        if (prepared.words.any { it.startsWith(query) }) {
            return 8_000 - (target.length - query.length).coerceAtMost(500)
        }

        if (prepared.initials.startsWith(query)) return 7_000

        val index = target.indexOf(query)
        if (index >= 0) return 6_000 - index * 10

        if (prepared.normalizedPackage.contains(query) && prepared.normalizedPackage.isNotEmpty()) return 3_000

        return subsequenceScore(target, query)
    }

    /**
     * Loose match: every character of the query appears in order. Consecutive hits and hits at
     * word boundaries score higher, so "cal" prefers "Calendar" over "Contacts List".
     */
    private fun subsequenceScore(target: String, query: String): Int {
        var score = 0
        var targetIndex = 0
        var previousMatch = -2
        for (character in query) {
            val found = target.indexOf(character, targetIndex)
            if (found < 0) return NO_MATCH
            score += when {
                found == previousMatch + 1 -> 30
                found == 0 || target[found - 1] in " ._-/&:+" -> 25
                else -> 5
            }
            previousMatch = found
            targetIndex = found + 1
        }
        // Always below the substring tier, and shorter labels win ties.
        return (1_000 + score - target.length.coerceAtMost(100)).coerceAtLeast(1)
    }

    /** Filters and orders [items] by relevance to [rawQuery]. */
    fun <T> rank(
        items: List<T>,
        rawQuery: String,
        labelOf: (T) -> String,
        packageOf: (T) -> String = { "" },
    ): List<T> = rankPrepared(items, rawQuery) { Prepared(labelOf(it), packageOf(it)) }

    /** As [rank], for items that carry their own [Prepared] keys. */
    fun <T> rankPrepared(items: List<T>, rawQuery: String, keyOf: (T) -> Prepared): List<T> {
        val query = normalize(rawQuery)
        if (query.isEmpty()) return items
        return items.asSequence()
            .map { item -> keyOf(item).let { key -> Triple(item, key, score(key, query)) } }
            .filter { it.third != NO_MATCH }
            .sortedWith(
                compareByDescending<Triple<T, Prepared, Int>> { it.third }
                    .thenBy { it.second.label.length }
                    .thenBy { it.second.label }
            )
            .map { it.first }
            .toList()
    }
}
