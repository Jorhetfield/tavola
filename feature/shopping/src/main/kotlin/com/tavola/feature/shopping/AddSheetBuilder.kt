package com.tavola.feature.shopping

import com.tavola.domain.model.CatalogProduct
import com.tavola.domain.model.ShoppingCatalog
import com.tavola.domain.model.ShoppingCategory
import com.tavola.domain.model.ShoppingCategorySuggester
import com.tavola.domain.model.ShoppingHistory
import com.tavola.domain.model.ShoppingHistoryEntry
import com.tavola.domain.model.ShoppingItem
import com.tavola.domain.model.ShoppingNames
import com.tavola.domain.model.ShoppingQuantityParser

/** Builds what the add sheet shows from what is typed, the list and the history of the group. */
internal object AddSheetBuilder {
    const val MAX_RECENT = 12
    const val MAX_RESULTS = 40

    /**
     * @param languageTag the language of the app (`es`, `en-GB`...), which decides the name a product of the catalog is shown and
     * saved with.
     */
    fun build(
        query: String,
        addedName: String?,
        languageTag: String,
        items: List<ShoppingItem>,
        history: List<ShoppingHistoryEntry>,
    ): AddSheetState {
        val typed = query.trim()
        val remembered = history.filter { entry -> !entry.hidden }.sortedWith(ShoppingHistory.mostRecentFirst)
        val tiles = Tiles(languageTag, items)
        return if (typed.isEmpty()) {
            AddSheetState(
                query = query,
                recent = remembered.take(MAX_RECENT).map { entry -> tiles.of(entry) },
                sections = ShoppingCategory.entries.mapNotNull { category ->
                    val products = ShoppingCatalog.inCategory(category)
                    if (products.isEmpty()) null else AddSection(category, products.map { product -> tiles.of(product) })
                },
                addedName = addedName,
            )
        } else {
            val results = resultsFor(typed, remembered, tiles)
            AddSheetState(
                query = query,
                results = results,
                creation = creationFor(typed, results),
                addedName = addedName,
            )
        }
    }

    /** The remembered products that match [typed] first (they are the group's own), then the products of the catalog that do. */
    private fun resultsFor(typed: String, remembered: List<ShoppingHistoryEntry>, tiles: Tiles): List<AddTile> {
        val fromHistory = remembered
            .filter { entry -> ShoppingNames.matches(entry.name, typed) || ShoppingNames.matches(tiles.nameOf(entry), typed) }
            .map { entry -> tiles.of(entry) }
        val taken = fromHistory.mapTo(mutableSetOf()) { tile -> tile.key }
        val fromCatalog = ShoppingCatalog.search(typed).filter { product -> product.id !in taken }.map { product -> tiles.of(product) }
        return (fromHistory + fromCatalog).take(MAX_RESULTS)
    }

    /** What typing [typed] would create, unless a result already is exactly that. */
    private fun creationFor(typed: String, results: List<AddTile>): AddCreation? {
        if (results.any { tile -> ShoppingNames.same(tile.name, typed) }) return null
        val parsed = ShoppingQuantityParser.parse(typed)
        val name = parsed.name.take(ShoppingItem.MAX_NAME_LENGTH).trim()
        if (name.isEmpty()) return null
        val category = ShoppingCategorySuggester.suggest(name) ?: ShoppingCategory.Other
        return AddCreation(name, parsed.quantity?.take(ShoppingItem.MAX_QUANTITY_LENGTH), category)
    }

    /** Makes the tiles, saying which of them are already on the list. */
    private class Tiles(private val languageTag: String, private val items: List<ShoppingItem>) {
        fun of(product: CatalogProduct): AddTile {
            val name = product.name(languageTag).capitalized()
            return AddTile(product.id, name, product.category, itemIdOf(product.id, name))
        }

        fun of(entry: ShoppingHistoryEntry): AddTile {
            val name = nameOf(entry)
            return AddTile(entry.id, name, entry.category, itemIdOf(entry.id, name))
        }

        /** An entry of a product of the catalog is called as the app speaks; any other is called as it was typed. */
        fun nameOf(entry: ShoppingHistoryEntry): String = ShoppingCatalog.byId(entry.id)?.name(languageTag)?.capitalized() ?: entry.name

        // Computed once: the history key of an item is the costly part and every tile of the catalog is compared with every item.
        private val itemKeys = items.map { item -> item to ShoppingHistory.keyFor(item.name) }

        private fun itemIdOf(key: String, name: String): String? = itemKeys
            .firstOrNull { (item, itemKey) -> itemKey == key || ShoppingNames.same(item.name, name) }
            ?.first
            ?.id
    }
}

/** The catalog writes its names in lowercase, so a tile says "Leche" and the item saved is called the same. */
private fun String.capitalized(): String = replaceFirstChar { character -> character.uppercase() }
