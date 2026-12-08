package com.tavola.domain.model

import java.text.Normalizer

/**
 * Something a feature that knows about food (a recipe) offers to put on the shopping list: a [name] and a [quantity] that is
 * already written for the person ("400 g"), or `null` when there is nothing to say (an ingredient "to taste").
 */
data class ShoppingCandidate(val name: String, val quantity: String? = null)

/** How the names of shopping items are compared, so "Tomates" and "tomate" are the same thing. */
object ShoppingNames {
    private val separators = Regex("""[^\p{L}\p{N}]+""")

    /** The letters and digits of [text] (in any script) as lowercase words without accents or anything else between them. */
    internal fun words(text: String): List<String> = Normalizer.normalize(text.lowercase(), Normalizer.Form.NFD)
        .filter { character -> Character.getType(character) != Character.NON_SPACING_MARK.toInt() }
        .split(separators)
        .filter { word -> word.isNotEmpty() }

    /** [text] as the words [words] finds, joined by single spaces: what two spellings of the same name have in common. */
    internal fun key(text: String): String = words(text).joinToString(" ")

    /** The keys that name the same thing as [key] by [same]: itself, then with a plural ending added or taken off. */
    internal fun spellings(key: String): List<String> = buildList {
        add(key)
        PLURAL_ENDINGS.forEach { ending ->
            add(key + ending)
            if (key.endsWith(ending)) add(key.removeSuffix(ending))
        }
    }

    /** Whether [first] and [second] name the same thing, ignoring case, accents, spacing and a plural "s" or "es" on the whole name. */
    fun same(first: String, second: String): Boolean {
        val left = words(first).joinToString(" ")
        val right = words(second).joinToString(" ")
        if (left.isEmpty() || right.isEmpty()) return false
        return left == right || PLURAL_ENDINGS.any { ending -> left + ending == right || right + ending == left }
    }

    /**
     * Whether every word of [query] starts a word of [name], ignoring case and accents: "pol as" finds "Pollo asado".
     * A blank query matches nothing.
     */
    fun matches(name: String, query: String): Boolean {
        val queryWords = words(query)
        if (queryWords.isEmpty()) return false
        val nameWords = words(name)
        return queryWords.all { queryWord -> nameWords.any { nameWord -> nameWord.startsWith(queryWord) } }
    }

    private val PLURAL_ENDINGS = listOf("s", "es")
}
