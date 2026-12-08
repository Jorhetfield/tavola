package com.tavola.feature.shopping

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tavola.domain.model.ShoppingCategory
import com.tavola.domain.model.ShoppingHistory
import com.tavola.domain.model.ShoppingHistoryEntry
import com.tavola.domain.model.ShoppingItem
import com.tavola.domain.model.ShoppingNames
import com.tavola.domain.repository.ShoppingRepository
import com.tavola.domain.time.NowProvider
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * The shopping list tab: the items as tiles grouped by category, where a tap buys one and a long press edits it, "Bought recently"
 * to add back what was bought by mistake, and the sheet that adds items.
 */
@HiltViewModel
class ShoppingViewModel @Inject constructor(private val shoppingRepository: ShoppingRepository, private val nowProvider: NowProvider) :
    ViewModel() {
    private val search = MutableStateFlow(AddSearch())
    private val languageTag = MutableStateFlow(Locale.getDefault().toLanguageTag())

    // Only touched from the main thread, like every handler of the ViewModel.
    private val tilesBeingSaved = mutableSetOf<String>()
    private var isCreating = false
    private val editing = MutableStateFlow<EditItemDraft?>(null)
    private val collapsed = MutableStateFlow<Set<ShoppingCategory>>(emptySet())
    private val retryCount = MutableStateFlow(0)
    private val removedItems = MutableStateFlow<List<ShoppingItem>>(emptyList())

    /** Every item; `null` if the repository failed to load them. */
    @OptIn(ExperimentalCoroutinesApi::class)
    private val items = retryCount.flatMapLatest {
        shoppingRepository.observeItems()
            .map<List<ShoppingItem>, List<ShoppingItem>?> { loaded -> loaded }
            .catch { emit(null) }
    }

    /** The history, only to offer "Bought recently": if it cannot be read (its rules are not published yet, say) the list still works. */
    @OptIn(ExperimentalCoroutinesApi::class)
    private val history: Flow<List<ShoppingHistoryEntry>> = retryCount.flatMapLatest {
        shoppingRepository.observeHistory().catch { emit(emptyList()) }
    }

    private val sheets = combine(search, languageTag, editing, removedItems) { typed, language, edited, removed ->
        Sheets(typed, language, edited, removed)
    }

    val uiState: StateFlow<ShoppingUiState> = combine(items, history, collapsed, sheets) { all, bought, closed, open ->
        if (all == null) {
            ShoppingUiState.Error
        } else {
            ShoppingUiState.Success(
                sections = all.groupedByCategory(),
                recentlyBought = ShoppingHistory.recentlyBought(bought, all, nowProvider.nowMillis()),
                collapsed = closed,
                addSheet = AddSheetBuilder.build(open.search.query, open.search.addedName, open.languageTag, all, bought),
                editing = open.editing,
                removedItems = open.removed,
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), ShoppingUiState.Loading)

    /** The language of the app, which decides the names the products of the catalog are shown and saved with. */
    fun onLanguageChange(tag: String) {
        languageTag.value = tag
    }

    /** The text is cut to the longest name an item can have, so what is typed is always what is saved. Typing clears the "added" notice. */
    fun onSearchChange(text: String) {
        search.value = AddSearch(query = text.take(ShoppingItem.MAX_NAME_LENGTH))
    }

    /** The sheet that adds items was closed: what was typed is dropped, so the next time it opens it is empty. */
    fun onAddSheetDismiss() {
        search.value = AddSearch()
    }

    fun onRetryClick() = retryCount.update { count -> count + 1 }

    /**
     * A tap on a tile of the sheet: a product that is not on the list is added (without a quantity, which is set by a long press on
     * it), and one that is on the list is taken off it again, which is how a tap by mistake is undone. The sheet stays open.
     */
    fun onAddTileClick(tileKey: String) {
        val tile = (uiState.value as? ShoppingUiState.Success)?.addSheet?.tileOf(tileKey) ?: return
        // A second tap while the first is still being saved would read the same state and add the product twice.
        if (!tilesBeingSaved.add(tileKey)) return
        viewModelScope.launch {
            try {
                if (tile.onList) {
                    shoppingRepository.removeItems(tile.itemIds)
                } else {
                    shoppingRepository.saveItem(ShoppingItem(id = "", name = tile.name, category = tile.category))
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                // Not saved, so the tile stays as the list says.
            } finally {
                tilesBeingSaved.remove(tileKey)
            }
        }
    }

    /**
     * Creates the product that was typed, with the quantity found in the text, and empties the search at once so the next one can be
     * typed (the sheet stays open); [AddSheetState.addedName] tells what was just created. If the product is already on the list only
     * its quantity is set, so it is never twice. If saving fails the text comes back (unless something else was typed meanwhile).
     */
    fun onCreateClick() {
        val sheet = (uiState.value as? ShoppingUiState.Success)?.addSheet ?: return
        val creation = sheet.creation ?: return
        // The state still shows the creation until the search is emptied, so a second tap (or the keyboard's action right after the
        // button) would create it twice.
        if (isCreating) return
        isCreating = true
        val typed = search.value
        search.value = AddSearch(addedName = creation.name)
        val existing = currentItems().firstOrNull { item -> ShoppingNames.same(item.name, creation.name) }
        viewModelScope.launch {
            try {
                if (existing != null) {
                    shoppingRepository.saveItem(existing.copy(quantity = creation.quantity ?: existing.quantity))
                } else {
                    shoppingRepository.saveItem(
                        ShoppingItem(id = "", name = creation.name, category = creation.category, quantity = creation.quantity),
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                search.update { current -> if (current.query.isEmpty()) typed else current }
            } finally {
                isCreating = false
            }
        }
    }

    /** A tap on a tile: the item is bought, so it leaves the list and shows up in "Bought recently". */
    fun onItemBuy(itemId: String) {
        val item = itemOf(itemId) ?: return
        viewModelScope.launch {
            try {
                shoppingRepository.buyItem(item)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                // Not saved, so the item stays as the list says.
            }
        }
    }

    /** A long press on a tile opens its edit sheet. */
    fun onItemEdit(itemId: String) {
        editing.value = itemOf(itemId)?.let { item -> EditItemDraft(item.id, item.name, item.quantity.orEmpty(), item.category) }
    }

    fun onEditQuantityChange(text: String) =
        editing.update { edited -> edited?.copy(quantity = text.take(ShoppingItem.MAX_QUANTITY_LENGTH)) }

    fun onEditCategoryPick(category: ShoppingCategory) = editing.update { edited -> edited?.copy(category = category) }

    /** The edit sheet was closed without saving: what was typed is dropped. */
    fun onEditDismiss() {
        editing.value = null
    }

    /** Saves the quantity and the category of the item being edited; if the item is gone meanwhile there is nothing to save. */
    fun onEditSave() {
        val edited = editing.value ?: return
        editing.value = null
        val item = itemOf(edited.itemId) ?: return
        viewModelScope.launch {
            try {
                shoppingRepository.saveItem(item.copy(quantity = edited.quantity, category = edited.category))
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                // Not saved, so the item stays as the list says.
            }
        }
    }

    /** Takes the item being edited off the list without buying it (it does not go to "Bought recently"), with Undo. */
    fun onEditRemove() {
        val edited = editing.value ?: return
        editing.value = null
        itemOf(edited.itemId)?.let { item -> remove(listOf(item)) }
    }

    /** Adds back something from "Bought recently", with the name and the category it had. */
    fun onRecentAdd(entryId: String) {
        val entry = (uiState.value as? ShoppingUiState.Success)?.recentlyBought?.firstOrNull { shown -> shown.id == entryId } ?: return
        viewModelScope.launch {
            try {
                shoppingRepository.saveItem(ShoppingItem(id = "", name = entry.name, category = entry.category))
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                // Not added, so it stays in "Bought recently".
            }
        }
    }

    fun onCategoryToggle(category: ShoppingCategory) =
        collapsed.update { closed -> if (category in closed) closed - category else closed + category }

    /** Saving the items again brings them back with the same id and time. If that fails the notice comes back so Undo can be tried again. */
    fun onRemoveUndo() {
        val items = removedItems.value
        if (items.isEmpty()) return
        removedItems.value = emptyList()
        viewModelScope.launch {
            try {
                items.forEach { item -> shoppingRepository.saveItem(item) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                removedItems.value = items
            }
        }
    }

    /** The "removed" notice ended without undo: there is nothing left to restore. */
    fun onRemovedShown() {
        removedItems.value = emptyList()
    }

    /** Removes [items] and, once they are gone, keeps them in [removedItems] so it can be undone. If it fails nothing is announced. */
    private fun remove(items: List<ShoppingItem>) {
        viewModelScope.launch {
            try {
                shoppingRepository.removeItems(items.map { item -> item.id })
                // Added to what is already waiting to be undone, so removing a second item does not lose the first one's Undo.
                removedItems.update { pending -> pending + items }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                // Not removed, so the items stay where they are.
            }
        }
    }

    private fun itemOf(itemId: String): ShoppingItem? = currentItems().firstOrNull { shown -> shown.id == itemId }

    private fun currentItems(): List<ShoppingItem> =
        (uiState.value as? ShoppingUiState.Success)?.sections?.flatMap { section -> section.items }.orEmpty()

    /** What the sheets and notices on top of the list hold, together so the state combines fewer flows at once. */
    private data class Sheets(val search: AddSearch, val languageTag: String, val editing: EditItemDraft?, val removed: List<ShoppingItem>)

    /** What is typed in the add sheet, and the product that was just created from it until something new is typed. */
    private data class AddSearch(val query: String = "", val addedName: String? = null)

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
