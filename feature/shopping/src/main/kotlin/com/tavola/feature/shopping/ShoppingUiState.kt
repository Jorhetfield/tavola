package com.tavola.feature.shopping

import androidx.compose.runtime.Immutable
import com.tavola.domain.model.ShoppingCategory
import com.tavola.domain.model.ShoppingHistoryEntry
import com.tavola.domain.model.ShoppingItem

/** The items of one [category], in the order they were added. */
@Immutable
data class ShoppingSection(val category: ShoppingCategory, val items: List<ShoppingItem>)

/** The edit sheet of one item: [itemId] says which, and the rest is what is typed so far (the name is not edited here). */
@Immutable
data class EditItemDraft(val itemId: String, val name: String, val quantity: String, val category: ShoppingCategory)

sealed interface ShoppingUiState {
    data object Loading : ShoppingUiState

    data object Error : ShoppingUiState

    /**
     * @property sections the list grouped by category, in the order of the categories; a category with no items is left out.
     * @property recentlyBought what was bought in the last day and is not on the list, the last bought first, to add it back in a tap.
     * @property collapsed the categories the person closed: their items are hidden and only the title shows.
     * @property addSheet what the sheet that adds items shows: what is typed and the tiles to add.
     * @property editing the item whose edit sheet is open, if any.
     * @property removedItems what was just removed without buying, while the removal can still be undone; empty if there is nothing to undo.
     */
    @Immutable
    data class Success(
        val sections: List<ShoppingSection>,
        val recentlyBought: List<ShoppingHistoryEntry> = emptyList(),
        val collapsed: Set<ShoppingCategory> = emptySet(),
        val addSheet: AddSheetState = AddSheetState(),
        val editing: EditItemDraft? = null,
        val removedItems: List<ShoppingItem> = emptyList(),
    ) : ShoppingUiState {
        val totalCount: Int = sections.sumOf { section -> section.items.size }
    }
}

/** Groups [this] by category, in the order of the categories, keeping the order of the list inside each one. */
internal fun List<ShoppingItem>.groupedByCategory(): List<ShoppingSection> = ShoppingCategory.entries.mapNotNull { category ->
    val inCategory = filter { item -> item.category == category }
    if (inCategory.isEmpty()) null else ShoppingSection(category, inCategory)
}
