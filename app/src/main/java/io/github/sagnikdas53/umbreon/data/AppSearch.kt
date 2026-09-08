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
     * Scores [label] against an already-normalized [query].
     *
     * The tiers, best first: exact title, title prefix, word prefix, initials ("gm" -> Google
     * Maps), substring, then a loose subsequence so typos and skipped letters still land.
     */
    fun score(label: String, query: String, packageName: String = ""): Int {
        if (query.isEmpty()) return 0
        val target = normalize(label)
        if (target.isEmpty()) return NO_MATCH

        if (target == query) return 10_000
        if (target.startsWith(query)) return 9_000 - (target.length - query.length).coerceAtMost(500)

        val words = target.split(separators).filter { it.isNotEmpty() }
        if (words.any { it.startsWith(query) }) return 8_000 - (target.length - query.length).coerceAtMost(500)

        if (words.size > 1) {
            val initials = words.joinToString("") { it.first().toString() }
            if (initials.startsWith(query)) return 7_000
        }

        val index = target.indexOf(query)
        if (index >= 0) return 6_000 - index * 10

        if (packageName.isNotEmpty() && normalize(packageName).contains(query)) return 3_000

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
    ): List<T> {
        val query = normalize(rawQuery)
        if (query.isEmpty()) return items
        return items.asSequence()
            .map { it to score(labelOf(it), query, packageOf(it)) }
            .filter { it.second != NO_MATCH }
            .sortedWith(
                compareByDescending<Pair<T, Int>> { it.second }
                    .thenBy { labelOf(it.first).length }
                    .thenBy { labelOf(it.first) }
            )
            .map { it.first }
            .toList()
    }
}
