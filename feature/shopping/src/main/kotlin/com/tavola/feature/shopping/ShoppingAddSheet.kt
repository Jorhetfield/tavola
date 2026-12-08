package com.tavola.feature.shopping

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridItemSpanScope
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.tavola.core.designsystem.field.TavolaTextField
import com.tavola.core.designsystem.sheet.TavolaModalBottomSheet
import com.tavola.core.designsystem.sheet.rememberSheetCloser
import com.tavola.core.designsystem.shopping.TavolaProductTile
import com.tavola.core.designsystem.theme.TavolaTheme

private const val SHEET_HEIGHT_FRACTION = 0.92f
private const val RECENT_PREFIX = "recent:"
private const val CATALOG_PREFIX = "catalog:"
private const val RESULT_PREFIX = "result:"
private const val CREATION_KEY = "creation"
private const val ADDED_KEY = "added"
private val TileMinWidth = 80.dp
private val CreationIconSize = 40.dp
private val FullWidth: LazyGridItemSpanScope.() -> GridItemSpan = { GridItemSpan(maxLineSpan) }

/**
 * The big bottom sheet that adds items: a search field on top and, below, "Recent" and the catalog by category as a grid of tiles.
 * A tap on a tile adds it and the sheet stays open; a tile already on the list shows a mark, and a second tap takes it off. Typing
 * filters the tiles and, when it names something new, offers to create it. It is closed by swiping it away, tapping outside or "Done".
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ShoppingAddSheet(sheet: AddSheetState, actions: ShoppingActions) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val close = rememberSheetCloser(sheetState, onClosed = actions.onAddSheetDismiss)
    // The keyboard waits for the sheet to be fully open: asking for it while the sheet is still sliding in makes the keyboard come
    // up first and cover the sheet.
    val sheetIsOpen = sheetState.currentValue == SheetValue.Expanded
    TavolaModalBottomSheet(onDismissRequest = actions.onAddSheetDismiss, sheetState = sheetState) {
        ShoppingAddSheetContent(
            sheet = sheet,
            actions = actions,
            onDone = close,
            modifier = Modifier.fillMaxHeight(SHEET_HEIGHT_FRACTION),
            readyForInput = sheetIsOpen,
        )
    }
}

/**
 * Stateless content of the sheet. Once it is [readyForInput] (the sheet is open) the search field takes the focus, so the keyboard
 * comes up on it, and again each time a product is created.
 */
@Composable
fun ShoppingAddSheetContent(
    sheet: AddSheetState,
    actions: ShoppingActions,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
    readyForInput: Boolean = false,
) {
    val spacing = TavolaTheme.spacing
    val focusRequester = remember { FocusRequester() }
    val gridState = rememberLazyGridState()

    LaunchedEffect(readyForInput, sheet.addedName) { if (readyForInput) focusRequester.requestFocus() }
    // What is shown changes with every letter typed, so the grid goes back to its start instead of staying where the old one was.
    LaunchedEffect(sheet.isSearching) { gridState.scrollToItem(0) }

    Column(modifier = modifier.imePadding(), verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = spacing.lg, end = spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.shopping_add_sheet_title),
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier
                    .weight(1f)
                    .semantics { heading() },
            )
            TextButton(onClick = onDone) { Text(stringResource(R.string.shopping_add_done)) }
        }
        TavolaTextField(
            value = sheet.query,
            onValueChange = actions.onSearchChange,
            label = stringResource(R.string.shopping_add_search_label),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.lg)
                .focusRequester(focusRequester),
            onImeAction = { if (sheet.creation != null) actions.onCreateClick() },
        )
        AddSheetGrid(sheet, actions, gridState, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun AddSheetGrid(sheet: AddSheetState, actions: ShoppingActions, state: LazyGridState, modifier: Modifier = Modifier) {
    val resources = LocalResources.current
    val spacing = TavolaTheme.spacing
    LazyVerticalGrid(
        columns = GridCells.Adaptive(TileMinWidth),
        state = state,
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = spacing.lg, vertical = spacing.sm),
        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
        verticalArrangement = Arrangement.spacedBy(spacing.sm),
    ) {
        sheet.addedName?.let { added -> item(key = ADDED_KEY, span = FullWidth) { AddedNotice(added) } }
        sheet.creation?.let { creation -> item(key = CREATION_KEY, span = FullWidth) { CreationRow(creation, actions.onCreateClick) } }
        if (sheet.isSearching) {
            tiles(sheet.results, RESULT_PREFIX, actions)
        } else {
            if (sheet.recent.isNotEmpty()) {
                titleItem(RECENT_PREFIX, resources.getString(R.string.shopping_add_recent_title))
                tiles(sheet.recent, RECENT_PREFIX, actions)
            }
            sheet.sections.forEach { section ->
                titleItem("$CATALOG_PREFIX${section.category.name}", resources.getString(section.category.labelRes))
                tiles(section.tiles, CATALOG_PREFIX, actions)
            }
        }
    }
}

private fun LazyGridScope.titleItem(key: String, title: String) {
    item(key = "title:$key", span = FullWidth) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .padding(top = TavolaTheme.spacing.sm, start = TavolaTheme.spacing.xs)
                .semantics { heading() },
        )
    }
}

private fun LazyGridScope.tiles(tiles: List<AddTile>, prefix: String, actions: ShoppingActions) {
    items(tiles, key = { tile -> "$prefix${tile.key}" }) { tile ->
        TavolaProductTile(
            name = tile.name,
            onClick = { actions.onAddTileClick(tile.key) },
            onLongClick = null,
            selected = tile.onList,
            onClickLabel = stringResource(if (tile.onList) R.string.shopping_add_tile_remove else R.string.shopping_add_tile_add),
        ) {
            ProductIcon(tile.name, tile.category)
        }
    }
}

/** What typing would create ("Add "Chicken""), with the quantity found in the text; a tap creates it. */
@Composable
private fun CreationRow(creation: AddCreation, onClick: () -> Unit) {
    val spacing = TavolaTheme.spacing
    val scheme = MaterialTheme.colorScheme
    Surface(shape = MaterialTheme.shapes.large, color = scheme.primaryContainer, contentColor = scheme.onPrimaryContainer) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = onClick)
                .padding(horizontal = spacing.md, vertical = spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.md),
        ) {
            Box(modifier = Modifier.size(CreationIconSize)) { ProductIcon(creation.name, creation.category) }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.shopping_add_create, creation.name),
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                )
                creation.quantity?.let { quantity ->
                    Text(
                        text = stringResource(R.string.shopping_add_create_quantity, quantity),
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }
            Icon(Icons.Rounded.Add, contentDescription = null)
        }
    }
}

/** "Added: Milk", shown once a product is created and gone as soon as something new is typed. */
@Composable
private fun AddedNotice(addedName: String) {
    val motion = MaterialTheme.motionScheme
    AnimatedContent(
        targetState = addedName,
        modifier = Modifier.animateContentSize(motion.defaultSpatialSpec()),
        transitionSpec = { fadeIn(motion.defaultEffectsSpec()) togetherWith fadeOut(motion.fastEffectsSpec()) },
        label = "shoppingAddedNotice",
    ) { name ->
        Row(
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(TavolaTheme.spacing.sm),
        ) {
            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
            Text(
                text = stringResource(R.string.shopping_add_added, name),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.tertiary,
            )
        }
    }
}
