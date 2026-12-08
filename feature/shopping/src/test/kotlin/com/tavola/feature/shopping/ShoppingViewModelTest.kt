package com.tavola.feature.shopping

import app.cash.turbine.ReceiveTurbine
import app.cash.turbine.test
import com.tavola.core.testing.fake.FakeShoppingRepository
import com.tavola.core.testing.fake.FixedNowProvider
import com.tavola.core.testing.rule.MainDispatcherExtension
import com.tavola.domain.model.ShoppingCategory
import com.tavola.domain.model.ShoppingHistoryEntry
import com.tavola.domain.model.ShoppingItem
import com.tavola.domain.repository.ShoppingRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

class ShoppingViewModelTest {
    @JvmField
    @RegisterExtension
    val mainDispatcher = MainDispatcherExtension()

    private val milk = ShoppingItem("milk", "Leche", ShoppingCategory.DairyAndEggs, createdAt = 1)
    private val tomatoes = ShoppingItem("tomatoes", "Tomates", ShoppingCategory.FruitAndVegetables, "1 kg", createdAt = 2)
    private val peppers = ShoppingItem("peppers", "Pimientos", ShoppingCategory.FruitAndVegetables, createdAt = 3)

    private val nowProvider = FixedNowProvider()

    private fun viewModel(vararg items: ShoppingItem) = viewModel(FakeShoppingRepository(items.toList()))

    /** The language is fixed to English so that the tests do not depend on the language of the machine they run on. */
    private fun viewModel(repository: ShoppingRepository) =
        ShoppingViewModel(repository, nowProvider).also { model -> model.onLanguageChange("en") }

    /** Removes an item without buying it, the way the person does: long press on its tile, then "Remove without buying". */
    private fun removeThroughEdit(viewModel: ShoppingViewModel, itemId: String) {
        viewModel.onItemEdit(itemId)
        viewModel.onEditRemove()
    }

    private suspend fun ReceiveTurbine<ShoppingUiState>.awaitSuccess(
        until: (ShoppingUiState.Success) -> Boolean = { true },
    ): ShoppingUiState.Success {
        while (true) {
            val state = awaitItem()
            if (state is ShoppingUiState.Success && until(state)) return state
        }
    }

    @Test
    fun `the list is grouped by category in the order of the categories`() = runTest {
        viewModel(milk, tomatoes).uiState.test {
            val state = awaitSuccess()

            assertEquals(
                listOf(ShoppingCategory.FruitAndVegetables, ShoppingCategory.DairyAndEggs),
                state.sections.map { section ->
                    section.category
                },
            )
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `inside a category the items keep the order they were added in`() = runTest {
        viewModel(peppers, tomatoes).uiState.test {
            val state = awaitSuccess()

            assertEquals(listOf("Tomates", "Pimientos"), state.sections.single().items.map { item -> item.name })
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `it counts the items on the list`() = runTest {
        viewModel(milk, tomatoes, peppers).uiState.test {
            assertEquals(3, awaitSuccess().totalCount)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `an empty list is a success with no sections`() = runTest {
        viewModel().uiState.test {
            assertTrue(awaitSuccess().sections.isEmpty())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `with nothing typed the sheet offers the catalog by category in the order of the categories`() = runTest {
        viewModel().uiState.test {
            val sheet = awaitSuccess().addSheet

            assertEquals(false, sheet.isSearching)
            assertEquals(ShoppingCategory.FruitAndVegetables, sheet.sections.first().category)
            val shown = sheet.sections.map { section -> section.category }
            assertEquals(ShoppingCategory.entries.filter { category -> category in shown }, shown)
            assertTrue(sheet.recent.isEmpty())
            assertEquals(null, sheet.creation)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `recent is the history of the group, the last used first and without what was forgotten`() = runTest {
        val history = listOf(
            ShoppingHistoryEntry("bread", "Pan", ShoppingCategory.Bakery, useCount = 1, lastUsedAt = 1),
            ShoppingHistoryEntry("milk", "Leche", ShoppingCategory.DairyAndEggs, useCount = 1, lastUsedAt = 3),
            ShoppingHistoryEntry("salt", "Sal", ShoppingCategory.Pantry, useCount = 1, lastUsedAt = 2, hidden = true),
            ShoppingHistoryEntry("pollo-asado", "Pollo asado", ShoppingCategory.MeatAndFish, useCount = 1, lastUsedAt = 2),
        )
        val viewModel = viewModel(FakeShoppingRepository(initialHistory = history))
        viewModel.onLanguageChange("es")
        viewModel.uiState.test {
            assertEquals(listOf("Leche", "Pollo asado", "Pan"), awaitSuccess().addSheet.recent.map { tile -> tile.name })
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `the products of the catalog are named in the language of the app`() = runTest {
        val viewModel = viewModel()
        viewModel.uiState.test {
            awaitSuccess()

            viewModel.onLanguageChange("es")
            val spanish = awaitSuccess { state -> state.addSheet.tileOf("milk")?.name == "Leche" }
            assertEquals("Leche", spanish.addSheet.tileOf("milk")?.name)

            viewModel.onLanguageChange("en-GB")
            assertEquals("Milk", awaitSuccess { state -> state.addSheet.tileOf("milk")?.name == "Milk" }.addSheet.tileOf("milk")?.name)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `tapping a tile adds the product without a quantity and the sheet marks it as on the list`() = runTest {
        val viewModel = viewModel()
        viewModel.uiState.test {
            awaitSuccess()
            viewModel.onLanguageChange("es")
            awaitSuccess { state -> state.addSheet.tileOf("milk")?.name == "Leche" }

            viewModel.onAddTileClick("milk")

            val state = awaitSuccess { loaded -> loaded.totalCount == 1 }
            val added = state.sections.single().items.single()
            assertEquals("Leche", added.name)
            assertEquals(ShoppingCategory.DairyAndEggs, added.category)
            assertEquals(null, added.quantity)
            assertEquals(listOf(added.id), state.addSheet.tileOf("milk")?.itemIds)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `tapping a tile that is on the list takes it off without buying it`() = runTest {
        val viewModel = viewModel(milk)
        viewModel.uiState.test {
            awaitSuccess { state -> state.addSheet.tileOf("milk")?.onList == true }

            viewModel.onAddTileClick("milk")

            val state = awaitSuccess { loaded -> loaded.totalCount == 0 }
            assertTrue(state.recentlyBought.isEmpty(), "taking it off is not buying it")
            assertEquals(false, state.addSheet.tileOf("milk")?.onList)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `tapping a marked tile takes off every item that is that product`() = runTest {
        val lowercaseMilk = ShoppingItem("milk-2", "leche", ShoppingCategory.DairyAndEggs, createdAt = 4)
        val viewModel = viewModel(milk, lowercaseMilk)
        viewModel.uiState.test {
            assertEquals(listOf("milk", "milk-2"), awaitSuccess().addSheet.tileOf("milk")?.itemIds)

            viewModel.onAddTileClick("milk")

            assertEquals(0, awaitSuccess { loaded -> loaded.totalCount == 0 }.totalCount)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `a product written another way is still marked as on the list`() = runTest {
        viewModel(tomatoes).uiState.test {
            val sheet = awaitSuccess().addSheet

            assertEquals(listOf("tomatoes"), sheet.tileOf("tomato")?.itemIds)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `typing filters the tiles, the group history first and then the catalog`() = runTest {
        val history = listOf(ShoppingHistoryEntry("pollo-asado", "Pollo asado", ShoppingCategory.MeatAndFish, useCount = 1, lastUsedAt = 1))
        val viewModel = viewModel(FakeShoppingRepository(initialHistory = history))
        viewModel.uiState.test {
            awaitSuccess()
            viewModel.onLanguageChange("es")

            viewModel.onSearchChange("poll")

            val sheet = awaitSuccess { state -> state.addSheet.isSearching && state.addSheet.results.isNotEmpty() }.addSheet
            assertEquals("Pollo asado", sheet.results.first().name)
            assertTrue(sheet.results.any { tile -> tile.key == "chicken" })
            assertTrue(sheet.recent.isEmpty() && sheet.sections.isEmpty(), "the catalog is only shown when nothing is typed")
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `typing something new offers to create it with the quantity found and the category guessed`() = runTest {
        val viewModel = viewModel()
        viewModel.uiState.test {
            awaitSuccess()

            viewModel.onSearchChange("Cosa rara 2 kg")
            val rare = awaitSuccess { state -> state.addSheet.creation != null }.addSheet.creation
            assertEquals(AddCreation("Cosa rara", "2 kg", ShoppingCategory.Other), rare)

            viewModel.onSearchChange("Detergente")
            val detergent = awaitSuccess { state -> state.addSheet.creation?.name == "Detergente" }.addSheet.creation
            assertEquals(ShoppingCategory.Household, detergent?.category)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `nothing is offered to create when a tile is exactly what was typed`() = runTest {
        val viewModel = viewModel()
        viewModel.uiState.test {
            awaitSuccess()
            viewModel.onLanguageChange("es")

            viewModel.onSearchChange("leche")

            val sheet = awaitSuccess { state -> state.addSheet.isSearching && state.addSheet.results.isNotEmpty() }.addSheet
            assertEquals("Leche", sheet.results.first().name)
            assertEquals(null, sheet.creation)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `creating adds the product with its quantity, empties the search and says what was added`() = runTest {
        val viewModel = viewModel()
        viewModel.uiState.test {
            awaitSuccess()
            viewModel.onSearchChange("  Pan de payés 1 ud ")
            awaitSuccess { state -> state.addSheet.creation != null }

            viewModel.onCreateClick()

            val state = awaitSuccess { loaded -> loaded.totalCount == 1 }
            val created = state.sections.single().items.single()
            assertEquals("Pan de payés", created.name)
            assertEquals("1 ud", created.quantity)
            assertEquals("", state.addSheet.query)
            assertEquals("Pan de payés", state.addSheet.addedName)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `creating something that is already on the list only sets its quantity`() = runTest {
        val viewModel = viewModel(milk)
        viewModel.uiState.test {
            awaitSuccess()
            viewModel.onSearchChange("Leche 2 l")
            awaitSuccess { state -> state.addSheet.creation != null }

            viewModel.onCreateClick()

            val state = awaitSuccess { loaded -> loaded.sections.singleOrNull()?.items?.singleOrNull()?.quantity == "2 l" }
            assertEquals(1, state.totalCount)
            assertEquals("milk", state.sections.single().items.single().id)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `creating with nothing to create does nothing`() = runTest {
        val viewModel = viewModel()
        viewModel.uiState.test {
            awaitSuccess()

            viewModel.onCreateClick()

            expectNoEvents()
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `typing again clears the added notice`() = runTest {
        val viewModel = viewModel()
        viewModel.uiState.test {
            awaitSuccess()
            viewModel.onSearchChange("Cosa rara")
            awaitSuccess { state -> state.addSheet.creation != null }
            viewModel.onCreateClick()
            awaitSuccess { state -> state.addSheet.addedName == "Cosa rara" }

            viewModel.onSearchChange("L")

            assertEquals(null, awaitSuccess { state -> state.addSheet.query == "L" }.addSheet.addedName)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `closing the sheet drops what was typed`() = runTest {
        val viewModel = viewModel()
        viewModel.uiState.test {
            awaitSuccess()
            viewModel.onSearchChange("Leche")
            awaitSuccess { state -> state.addSheet.isSearching }

            viewModel.onAddSheetDismiss()

            assertEquals("", awaitSuccess { state -> !state.addSheet.isSearching }.addSheet.query)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `what is typed is cut to the longest name an item can have`() = runTest {
        val viewModel = viewModel()
        viewModel.uiState.test {
            awaitSuccess()

            viewModel.onSearchChange("a".repeat(ShoppingItem.MAX_NAME_LENGTH + 20))

            assertEquals(ShoppingItem.MAX_NAME_LENGTH, awaitSuccess { state -> state.addSheet.isSearching }.addSheet.query.length)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `buying an item takes it off the list and shows it in bought recently`() = runTest {
        val viewModel = viewModel(milk, tomatoes)
        viewModel.uiState.test {
            awaitSuccess()

            viewModel.onItemBuy("milk")

            val state = awaitSuccess { loaded -> loaded.recentlyBought.isNotEmpty() }
            assertEquals(listOf("Tomates"), state.sections.flatMap { section -> section.items }.map { item -> item.name })
            assertEquals(listOf("Leche"), state.recentlyBought.map { entry -> entry.name })
            assertTrue(state.removedItems.isEmpty(), "buying is undone from bought recently, not with an Undo")
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `adding back something bought recently puts it on the list again with its category`() = runTest {
        val viewModel = viewModel(milk)
        viewModel.uiState.test {
            awaitSuccess()
            viewModel.onItemBuy("milk")
            val bought = awaitSuccess { state -> state.recentlyBought.isNotEmpty() }

            viewModel.onRecentAdd(bought.recentlyBought.single().id)

            val state = awaitSuccess { loaded -> loaded.totalCount == 1 && loaded.recentlyBought.isEmpty() }
            assertEquals(ShoppingCategory.DairyAndEggs, state.sections.single().category)
            assertEquals("Leche", state.sections.single().items.single().name)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `bought recently only has what was bought in the last day`() = runTest {
        val day = 24 * 60 * 60 * 1000L
        nowProvider.millis = 3 * day
        val history = listOf(
            ShoppingHistoryEntry("bread", "Pan", ShoppingCategory.Bakery, lastBoughtAt = 3 * day - day / 2),
            ShoppingHistoryEntry("salt", "Sal", ShoppingCategory.Pantry, lastBoughtAt = 3 * day - 2 * day),
        )
        val viewModel = viewModel(FakeShoppingRepository(initialHistory = history))
        viewModel.uiState.test {
            assertEquals(listOf("Pan"), awaitSuccess().recentlyBought.map { entry -> entry.name })
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `a history that cannot be read does not break the list`() = runTest {
        val repository = object : ShoppingRepository by FakeShoppingRepository(listOf(milk)) {
            override fun observeHistory(): Flow<List<ShoppingHistoryEntry>> = flow { error("permission denied") }
        }
        viewModel(repository).uiState.test {
            val state = awaitSuccess()

            assertEquals(1, state.totalCount)
            assertTrue(state.recentlyBought.isEmpty())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `a long press opens the edit sheet with the item, and closing it drops what was typed`() = runTest {
        val viewModel = viewModel(tomatoes)
        viewModel.uiState.test {
            awaitSuccess()

            viewModel.onItemEdit("tomatoes")
            assertEquals(
                EditItemDraft("tomatoes", "Tomates", "1 kg", ShoppingCategory.FruitAndVegetables),
                awaitSuccess { state -> state.editing != null }.editing,
            )

            viewModel.onEditQuantityChange("3 kg")
            awaitSuccess { state -> state.editing?.quantity == "3 kg" }
            viewModel.onEditDismiss()
            val closed = awaitSuccess { state -> state.editing == null }
            assertEquals("1 kg", closed.sections.single().items.single().quantity)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `saving the edit changes the quantity and the category and keeps the time the item was added`() = runTest {
        val viewModel = viewModel(milk, tomatoes)
        viewModel.uiState.test {
            awaitSuccess()
            viewModel.onItemEdit("milk")
            awaitSuccess { state -> state.editing != null }
            viewModel.onEditQuantityChange("  2 l ")
            viewModel.onEditCategoryPick(ShoppingCategory.Drinks)
            awaitSuccess { state -> state.editing?.category == ShoppingCategory.Drinks }

            viewModel.onEditSave()

            val state = awaitSuccess { loaded ->
                loaded.editing == null && loaded.sections.any { section -> section.category == ShoppingCategory.Drinks }
            }
            val saved = state.sections.first { section -> section.category == ShoppingCategory.Drinks }.items.single()
            assertEquals("milk", saved.id)
            assertEquals("2 l", saved.quantity)
            assertEquals(1L, saved.createdAt)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `the quantity of the edit is cut to the longest one an item can have`() = runTest {
        val viewModel = viewModel(milk)
        viewModel.uiState.test {
            awaitSuccess()
            viewModel.onItemEdit("milk")
            awaitSuccess { state -> state.editing != null }

            viewModel.onEditQuantityChange("b".repeat(ShoppingItem.MAX_QUANTITY_LENGTH + 20))

            val edited = awaitSuccess { state -> state.editing?.quantity?.isNotEmpty() == true }
            assertEquals(ShoppingItem.MAX_QUANTITY_LENGTH, edited.editing?.quantity?.length)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `editing an item that is not on the list opens nothing`() = runTest {
        val viewModel = viewModel(milk)
        viewModel.uiState.test {
            awaitSuccess()

            viewModel.onItemEdit("ghost")

            expectNoEvents()
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `a category can be collapsed and opened again`() = runTest {
        val viewModel = viewModel(milk)
        viewModel.uiState.test {
            awaitSuccess()

            viewModel.onCategoryToggle(ShoppingCategory.DairyAndEggs)
            assertEquals(setOf(ShoppingCategory.DairyAndEggs), awaitSuccess { state -> state.collapsed.isNotEmpty() }.collapsed)

            viewModel.onCategoryToggle(ShoppingCategory.DairyAndEggs)
            assertTrue(awaitSuccess { state -> state.collapsed.isEmpty() }.collapsed.isEmpty())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `removing an item takes it out of the list and offers to undo it`() = runTest {
        val viewModel = viewModel(milk, tomatoes)
        viewModel.uiState.test {
            awaitSuccess()

            removeThroughEdit(viewModel, "milk")

            val state = awaitSuccess { loaded -> loaded.removedItems.isNotEmpty() }
            assertEquals(listOf(milk), state.removedItems)
            assertEquals(listOf("Tomates"), state.sections.flatMap { section -> section.items }.map { item -> item.name })
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `undoing a removal brings the item back in its place`() = runTest {
        val viewModel = viewModel(milk, tomatoes)
        viewModel.uiState.test {
            awaitSuccess()
            removeThroughEdit(viewModel, "milk")
            awaitSuccess { state -> state.removedItems.isNotEmpty() }

            viewModel.onRemoveUndo()

            val state = awaitSuccess { loaded -> loaded.removedItems.isEmpty() && loaded.totalCount == 2 }
            assertEquals(
                listOf(ShoppingCategory.FruitAndVegetables, ShoppingCategory.DairyAndEggs),
                state.sections.map { section ->
                    section.category
                },
            )
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `removing a second item keeps the first one's undo`() = runTest {
        val viewModel = viewModel(milk, tomatoes)
        viewModel.uiState.test {
            awaitSuccess()

            removeThroughEdit(viewModel, "milk")
            awaitSuccess { state -> state.removedItems.size == 1 }
            removeThroughEdit(viewModel, "tomatoes")
            val state = awaitSuccess { loaded -> loaded.removedItems.size == 2 }
            assertEquals(setOf("milk", "tomatoes"), state.removedItems.map { item -> item.id }.toSet())

            viewModel.onRemoveUndo()
            assertEquals(2, awaitSuccess { loaded -> loaded.removedItems.isEmpty() && loaded.totalCount == 2 }.totalCount)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `when the removed notice ends there is nothing left to undo`() = runTest {
        val viewModel = viewModel(milk)
        viewModel.uiState.test {
            awaitSuccess()
            removeThroughEdit(viewModel, "milk")
            awaitSuccess { state -> state.removedItems.isNotEmpty() }

            viewModel.onRemovedShown()

            assertTrue(awaitSuccess { state -> state.removedItems.isEmpty() }.removedItems.isEmpty())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `a repository that fails to load shows the error and retrying loads again`() = runTest {
        var attempts = 0
        val repository = object : ShoppingRepository by FakeShoppingRepository(listOf(milk)) {
            override fun observeItems(): Flow<List<ShoppingItem>> = flow {
                if (attempts++ == 0) error("no connection")
                emit(listOf(milk))
            }
        }
        val viewModel = viewModel(repository)
        viewModel.uiState.test {
            while (awaitItem() !is ShoppingUiState.Error) Unit

            viewModel.onRetryClick()

            assertEquals(1, awaitSuccess().totalCount)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `the subtitle counts what is left and is empty for an empty list`() {
        val some = ShoppingUiState.Success(listOf(milk, peppers).groupedByCategory())
        val none = ShoppingUiState.Success(emptyList())

        assertEquals("2 pendientes", subtitleOf(some, pending = "2 pendientes"))
        assertEquals(null, subtitleOf(none, pending = "0 pendientes"))
    }
}
