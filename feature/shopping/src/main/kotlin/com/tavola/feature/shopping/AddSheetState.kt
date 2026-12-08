package com.tavola.feature.shopping

import androidx.compose.runtime.Immutable
import com.tavola.domain.model.ShoppingCategory

/**
 * A product the add sheet offers as a tile. [key] identifies it in the sheet (the history key of the product, so the same product is
 * the same tile wherever it shows up), [name] is what the tile says and what is saved when it is added. [itemIds] are the ids of the
 * items of the list that are this product, none if it is not on the list: a tile on the list shows a mark and a tap removes them.
 */
@Immutable
data class AddTile(val key: String, val name: String, val category: ShoppingCategory, val itemIds: List<String> = emptyList()) {
    val onList: Boolean get() = itemIds.isNotEmpty()
}

/** The tiles of the catalog that belong to one [category]. */
@Immutable
data class AddSection(val category: ShoppingCategory, val tiles: List<AddTile>)

/**
 * What the person typed to create a product the sheet does not know ("Chicken 1 kg"): the [name] and [quantity] found in it and the
 * [category] guessed from the name, which is what the tile of the new product will have.
 */
@Immutable
data class AddCreation(val name: String, val quantity: String?, val category: ShoppingCategory)

/**
 * The sheet that adds items: a search field and, below, either "Recent" and the catalog by category (nothing typed) or what matches
 * what is typed, with [creation] first when it names something new. [addedName] is the product that was just created (the sheet stays
 * open for the next one) until something new is typed.
 */
@Immutable
data class AddSheetState(
    val query: String = "",
    val recent: List<AddTile> = emptyList(),
    val sections: List<AddSection> = emptyList(),
    val results: List<AddTile> = emptyList(),
    val creation: AddCreation? = null,
    val addedName: String? = null,
) {
    val isSearching: Boolean get() = query.isNotBlank()

    /** The tile of the sheet with this [key], wherever it is shown. */
    fun tileOf(key: String): AddTile? = (recent + sections.flatMap { section -> section.tiles } + results).firstOrNull { tile ->
        tile.key ==
            key
    }
}
