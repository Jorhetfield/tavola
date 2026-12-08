package com.tavola.domain.model

/** What was typed to create a product, split into the [name] and the [quantity] found in it (`null` when there is none). */
data class ParsedShoppingText(val name: String, val quantity: String?)

/**
 * Finds the quantity in a text typed to create a product: "Chicken 1 kg" is the name "Chicken" and the quantity "1 kg", and "2 milk"
 * is "milk" and "2". A quantity is a number (with an optional decimal part) and a unit, at the end ("Leche 2 l"), or a number with an
 * optional unit at the start ("2 milk", "2 l de leche"): a number alone at the end stays in the name ("Pañales talla 3").
 * A number that is part of the name ("7up", "Vitamina B12", "Pack 6 cervezas") is left in it, and so is a text that would leave no
 * name at all ("2 kg").
 */
object ShoppingQuantityParser {
    private const val NUMBER = """\d+(?:[.,]\d+)?"""
    private val unitWords = listOf(
        "kg", "g", "gr", "mg", "l", "lt", "ml", "cl", "ud", "uds", "un", "pack", "packs", "lata", "latas", "botella", "botellas",
        "bolsa", "bolsas", "paquete", "paquetes", "caja", "cajas", "docena", "docenas", "dozen",
    )

    // The longest units first, so "kg" is not read as "k" and "uds" is not cut to "ud"; a unit must not run into the next letter.
    private val unit = unitWords.sortedByDescending { word -> word.length }.joinToString("|") + """(?![\p{L}])"""
    private val unitSet = unitWords.toSet()

    private val leading = Regex("""^($NUMBER)(?:\s*($unit))?\s+(?:(?:de|of)\s+)?(.+)$""", RegexOption.IGNORE_CASE)
    private val trailing = Regex("""^(.+?)\s+($NUMBER)\s*($unit)$""", RegexOption.IGNORE_CASE)

    fun parse(text: String): ParsedShoppingText {
        val clean = text.trim()
        leading.find(clean)?.let { found ->
            val (number, unitText, rest) = found.destructured
            if (isName(rest)) return ParsedShoppingText(rest.trim(), quantityOf(number, unitText))
        }
        trailing.find(clean)?.let { found ->
            val (rest, number, unitText) = found.destructured
            if (isName(rest)) return ParsedShoppingText(rest.trim(), quantityOf(number, unitText))
        }
        return ParsedShoppingText(clean, null)
    }

    /** Whether [text] can be a name: it has a letter and is not just a unit ("2 kg" is not "kg" twice). */
    private fun isName(text: String): Boolean {
        val clean = text.trim()
        return clean.any { character -> character.isLetter() } && clean.lowercase() !in unitSet
    }

    private fun quantityOf(number: String, unitText: String): String = if (unitText.isEmpty()) number else "$number ${unitText.lowercase()}"
}
