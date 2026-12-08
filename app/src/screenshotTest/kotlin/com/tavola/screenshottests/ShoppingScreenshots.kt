package com.tavola.screenshottests

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.SetMeal
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.android.tools.screenshot.PreviewTest
import com.tavola.core.designsystem.choice.TavolaChoiceTile
import com.tavola.core.designsystem.preview.TavolaAdaptivePreviews
import com.tavola.core.designsystem.preview.TavolaFontScalePreviews
import com.tavola.core.designsystem.preview.TavolaPreviews
import com.tavola.core.designsystem.preview.TavolaScreenPreviews
import com.tavola.core.designsystem.shopping.TavolaProductTile
import com.tavola.core.designsystem.shopping.TavolaShoppingCategoryHeader
import com.tavola.core.designsystem.theme.TavolaTheme
import com.tavola.domain.model.ShoppingCandidate
import com.tavola.domain.model.ShoppingCategory
import com.tavola.domain.model.ShoppingHistoryEntry
import com.tavola.domain.model.ShoppingItem
import com.tavola.feature.shopping.AddCreation
import com.tavola.feature.shopping.AddSection
import com.tavola.feature.shopping.AddSheetState
import com.tavola.feature.shopping.AddTile
import com.tavola.feature.shopping.AddToShoppingActions
import com.tavola.feature.shopping.AddToShoppingContent
import com.tavola.feature.shopping.AddToShoppingRow
import com.tavola.feature.shopping.AddToShoppingUiState
import com.tavola.feature.shopping.EditItemDraft
import com.tavola.feature.shopping.ShoppingActions
import com.tavola.feature.shopping.ShoppingAddSheetContent
import com.tavola.feature.shopping.ShoppingContent
import com.tavola.feature.shopping.ShoppingEditSheetContent
import com.tavola.feature.shopping.ShoppingSection
import com.tavola.feature.shopping.ShoppingUiState

private val shoppingSections = listOf(
    ShoppingSection(
        ShoppingCategory.FruitAndVegetables,
        listOf(
            ShoppingItem("tomatoes", "Tomates", ShoppingCategory.FruitAndVegetables, "1 kg"),
            ShoppingItem("peppers", "Pimientos rojos", ShoppingCategory.FruitAndVegetables),
        ),
    ),
    ShoppingSection(ShoppingCategory.MeatAndFish, listOf(ShoppingItem("hake", "Merluza", ShoppingCategory.MeatAndFish, "500 g"))),
    ShoppingSection(ShoppingCategory.DairyAndEggs, listOf(ShoppingItem("feta", "Queso feta", ShoppingCategory.DairyAndEggs))),
    ShoppingSection(
        ShoppingCategory.Pantry,
        listOf(
            ShoppingItem("oil", "Aceite de oliva virgen extra", ShoppingCategory.Pantry, "1 l"),
            ShoppingItem("rice", "Arroz bomba", ShoppingCategory.Pantry),
        ),
    ),
)

private val recentlyBought = listOf(
    ShoppingHistoryEntry("milk", "Leche", ShoppingCategory.DairyAndEggs, lastBoughtAt = 2),
    ShoppingHistoryEntry("bread", "Pan", ShoppingCategory.Bakery, lastBoughtAt = 1),
    ShoppingHistoryEntry("tarta-de-la-abuela", "Tarta de la abuela", ShoppingCategory.Other, lastBoughtAt = 0),
)

@Composable
private fun Shopping(state: ShoppingUiState) {
    TavolaTheme { ShoppingContent(state, ShoppingActions(), addSheetOpen = false) }
}

/** The shopping list in phone (light and dark), foldable and tablet. */
@PreviewTest
@TavolaAdaptivePreviews
@Composable
fun ShoppingScreenshot() = Shopping(ShoppingUiState.Success(shoppingSections, recentlyBought = recentlyBought))

@PreviewTest
@TavolaScreenPreviews
@Composable
fun ShoppingEmptyScreenshot() = Shopping(ShoppingUiState.Success(emptyList()))

/** Everything bought: the list is empty and what was just bought waits to be added back. */
@PreviewTest
@TavolaScreenPreviews
@Composable
fun ShoppingAllBoughtScreenshot() = Shopping(ShoppingUiState.Success(emptyList(), recentlyBought = recentlyBought))

/** Two categories closed: only their title and count show. */
@PreviewTest
@TavolaScreenPreviews
@Composable
fun ShoppingCollapsedScreenshot() = Shopping(
    ShoppingUiState.Success(
        shoppingSections,
        recentlyBought = recentlyBought,
        collapsed = setOf(ShoppingCategory.FruitAndVegetables, ShoppingCategory.Pantry),
    ),
)

@PreviewTest
@TavolaScreenPreviews
@Composable
fun ShoppingErrorScreenshot() = Shopping(ShoppingUiState.Error)

/** Large text, where names and quantities have to wrap instead of being cut. */
@PreviewTest
@TavolaFontScalePreviews
@Composable
fun ShoppingFontScaleScreenshot() = Shopping(ShoppingUiState.Success(shoppingSections, recentlyBought = recentlyBought))

/** The sheet content on a surface with the shape of the sheet (the real sheet is a window and is not captured). */
@Composable
private fun SheetSurface(sheetHeight: Dp = 720.dp, content: @Composable () -> Unit) {
    TavolaTheme {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(sheetHeight),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            shape = MaterialTheme.shapes.extraLarge.copy(bottomStart = CornerSize(0f), bottomEnd = CornerSize(0f)),
        ) {
            content()
        }
    }
}

private val sheetRecent = listOf(
    AddTile("milk", "Leche", ShoppingCategory.DairyAndEggs, itemIds = listOf("milk-item")),
    AddTile("bread", "Pan", ShoppingCategory.Bakery),
    AddTile("pollo-asado", "Pollo asado", ShoppingCategory.MeatAndFish),
)

private val sheetSections = listOf(
    AddSection(
        ShoppingCategory.FruitAndVegetables,
        listOf(
            AddTile("tomato", "Tomate", ShoppingCategory.FruitAndVegetables, itemIds = listOf("tomato-item")),
            AddTile("lemon", "Limón", ShoppingCategory.FruitAndVegetables),
            AddTile("pepper", "Pimiento", ShoppingCategory.FruitAndVegetables),
            AddTile("olive-oil", "Aceite de oliva virgen extra", ShoppingCategory.Pantry),
        ),
    ),
    AddSection(
        ShoppingCategory.MeatAndFish,
        listOf(AddTile("chicken", "Pollo", ShoppingCategory.MeatAndFish), AddTile("hake", "Merluza", ShoppingCategory.MeatAndFish)),
    ),
)

@Composable
private fun AddSheet(sheet: AddSheetState, sheetHeight: Dp = 720.dp) {
    SheetSurface(sheetHeight) { ShoppingAddSheetContent(sheet, ShoppingActions(), onDone = {}, modifier = Modifier.fillMaxSize()) }
}

/** The sheet with nothing typed: "Recent" and the catalog by category, with a mark on what is already on the list. */
@PreviewTest
@TavolaPreviews
@Composable
fun ShoppingAddSheetScreenshot() = AddSheet(AddSheetState(recent = sheetRecent, sections = sheetSections))

/** The sheet with something new typed: the first option creates it, with the quantity found in the text. */
@PreviewTest
@TavolaPreviews
@Composable
fun ShoppingAddSheetSearchScreenshot() = AddSheet(
    AddSheetState(
        query = "Pollo 1 kg",
        results = listOf(
            AddTile("chicken", "Pollo", ShoppingCategory.MeatAndFish),
            AddTile("pollo-asado", "Pollo asado", ShoppingCategory.MeatAndFish),
        ),
        creation = AddCreation("Pollo", "1 kg", ShoppingCategory.MeatAndFish),
    ),
)

/** The sheet right after creating a product, ready for the next one. */
@PreviewTest
@TavolaPreviews
@Composable
fun ShoppingAddSheetAddedScreenshot() = AddSheet(AddSheetState(addedName = "Leche", recent = sheetRecent, sections = sheetSections))

@PreviewTest
@TavolaFontScalePreviews
@Composable
fun ShoppingAddSheetFontScaleScreenshot() = AddSheet(AddSheetState(recent = sheetRecent, sections = sheetSections))

@Composable
private fun EditSheet(draft: EditItemDraft, sheetHeight: Dp = 720.dp) {
    SheetSurface(sheetHeight) { ShoppingEditSheetContent(draft, ShoppingActions(), onSaveClick = {}, onRemoveClick = {}) }
}

/** The sheet that edits an item, opened with a long press on its tile. */
@PreviewTest
@TavolaPreviews
@Composable
fun ShoppingEditSheetScreenshot() = EditSheet(EditItemDraft("tomatoes", "Tomates", "1 kg", ShoppingCategory.FruitAndVegetables))

/** The edit sheet at large text, with a name that wraps and the category tiles going down to two columns. */
@PreviewTest
@TavolaFontScalePreviews
@Composable
fun ShoppingEditSheetFontScaleScreenshot() =
    EditSheet(EditItemDraft("oil", "Aceite de oliva virgen extra de la cooperativa", "1 l", ShoppingCategory.Pantry), sheetHeight = 1600.dp)

@PreviewTest
@TavolaPreviews
@Composable
fun ShoppingComponentsScreenshot() {
    TavolaTheme {
        Column(
            modifier = Modifier.padding(TavolaTheme.spacing.lg),
            verticalArrangement = Arrangement.spacedBy(TavolaTheme.spacing.sm),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(TavolaTheme.spacing.sm)) {
                TavolaChoiceTile("Frutas y verduras", Icons.Rounded.Eco, selected = true, onClick = {}, modifier = Modifier.weight(1f))
                TavolaChoiceTile("Carne y pescado", Icons.Rounded.SetMeal, selected = false, onClick = {}, modifier = Modifier.weight(1f))
                TavolaChoiceTile("Despensa", Icons.Rounded.Inventory2, selected = false, onClick = {}, modifier = Modifier.weight(1f))
            }
            TavolaShoppingCategoryHeader("Frutas y verduras", Icons.Rounded.Eco, count = 4, expanded = true, onToggleClick = {})
            Row(horizontalArrangement = Arrangement.spacedBy(TavolaTheme.spacing.sm)) {
                TavolaProductTile("Tomates", onClick = {}, onLongClick = {}, modifier = Modifier.weight(1f), quantity = "1 kg") {
                    Icon(Icons.Rounded.Eco, contentDescription = null)
                }
                TavolaProductTile("Aceite de oliva virgen extra", onClick = {}, onLongClick = {}, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.Inventory2, contentDescription = null)
                }
                TavolaProductTile("Pan", onClick = {}, onLongClick = null, modifier = Modifier.weight(1f), muted = true) {
                    Icon(Icons.Rounded.Eco, contentDescription = null)
                }
                TavolaProductTile("Leche", onClick = {}, onLongClick = null, modifier = Modifier.weight(1f), selected = true) {
                    Icon(Icons.Rounded.Eco, contentDescription = null)
                }
            }
            TavolaShoppingCategoryHeader("Carne y pescado", Icons.Rounded.SetMeal, count = 1, expanded = false, onToggleClick = {})
        }
    }
}

private val offered = listOf(
    ShoppingCandidate("Arroz bomba", "400 g"),
    ShoppingCandidate("Caldo de pollo", "1,2 l"),
    ShoppingCandidate("Pollo troceado", "1 kg"),
    ShoppingCandidate("Azafrán", "1 pizca"),
    ShoppingCandidate("Aceite de oliva", "4 cdas"),
    ShoppingCandidate("Sal"),
)

private fun pickRows(vararg unpicked: Int, onList: Set<Int> = setOf(4)): AddToShoppingUiState.Success = AddToShoppingUiState.Success(
    offered.mapIndexed { index, candidate ->
        AddToShoppingRow(index, candidate, onList = index in onList, selected = index !in onList && index !in unpicked.toSet())
    },
)

@Composable
private fun AddToShopping(state: AddToShoppingUiState) {
    SheetSurface { AddToShoppingContent(state, AddToShoppingActions()) }
}

/** The sheet that adds the ingredients of a recipe: everything picked but what is already on the list. */
@PreviewTest
@TavolaPreviews
@Composable
fun AddToShoppingScreenshot() = AddToShopping(pickRows())

/** Some ingredients unpicked, as when the person already has them at home. */
@PreviewTest
@TavolaPreviews
@Composable
fun AddToShoppingUnpickedScreenshot() = AddToShopping(pickRows(1, 5))

@PreviewTest
@TavolaFontScalePreviews
@Composable
fun AddToShoppingFontScaleScreenshot() = AddToShopping(pickRows(1))

@PreviewTest
@TavolaPreviews
@Composable
fun AddToShoppingErrorScreenshot() = AddToShopping(AddToShoppingUiState.Error)
