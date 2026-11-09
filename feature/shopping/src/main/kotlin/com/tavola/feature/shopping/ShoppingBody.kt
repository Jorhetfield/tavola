package com.tavola.feature.shopping

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridItemScope
import androidx.compose.foundation.lazy.grid.LazyGridItemSpanScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.tavola.core.designsystem.motion.LocalPlayedEntrances
import com.tavola.core.designsystem.motion.PlayedEntrances
import com.tavola.core.designsystem.motion.staggeredEntrance
import com.tavola.core.designsystem.shopping.TavolaProductTile
import com.tavola.core.designsystem.shopping.TavolaShoppingCategoryHeader
import com.tavola.core.designsystem.theme.TavolaTheme

private const val EMPTY_KEY = "empty"
private const val RECENT_KEY = "recent"
private val TileMinWidth = 80.dp
private val FullWidth: LazyGridItemSpanScope.() -> GridItemSpan = { GridItemSpan(maxLineSpan) }

/**
 * The items as a grid of tiles by category (a title that opens and closes each group, then its tiles), the empty state when there is
 * nothing, and "Bought recently" at the end. It is [TileMinWidth] wide at least, so a phone gets four columns and a tablet more.
 */
@Composable
internal fun ShoppingBody(state: ShoppingUiState.Success, actions: ShoppingActions, contentPadding: PaddingValues) {
    val spacing = TavolaTheme.spacing
    // The cascade plays once per tile (the shell keeps the set), so changing tab or coming back does not replay it.
    val played = LocalPlayedEntrances.current ?: remember { PlayedEntrances() }
    // How many tiles come before each section, so the cascade runs through the whole list and not once per section.
    val tilesBefore = remember(state.sections) { state.sections.runningFold(0) { count, section -> count + section.items.size } }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(TileMinWidth),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = spacing.lg,
            end = spacing.lg,
            top = contentPadding.calculateTopPadding() + spacing.sm,
            bottom = contentPadding.calculateBottomPadding(),
        ),
        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
        verticalArrangement = Arrangement.spacedBy(spacing.sm),
    ) {
        if (state.sections.isEmpty()) {
            item(key = EMPTY_KEY, span = FullWidth) { ShoppingEmpty() }
        }
        state.sections.forEachIndexed { sectionIndex, section ->
            val expanded = section.category !in state.collapsed
            item(key = "header:${section.category.name}", span = FullWidth) {
                CategoryHeader(section, expanded, onToggleClick = { actions.onCategoryToggle(section.category) })
            }
            if (expanded) {
                itemsIndexed(section.items, key = { _, item -> item.id }) { indexInSection, item ->
                    TavolaProductTile(
                        name = item.name,
                        quantity = item.quantity,
                        onClick = { actions.onItemBuy(item.id) },
                        onLongClick = { actions.onItemEdit(item.id) },
                        onClickLabel = stringResource(R.string.shopping_tile_buy),
                        onLongClickLabel = stringResource(R.string.shopping_tile_edit),
                        modifier = Modifier
                            .staggeredEntrance(
                                key = "shopping:${item.id}",
                                index = tilesBefore[sectionIndex] + indexInSection,
                                played = played,
                            )
                            .then(itemMotion()),
                    ) {
                        ProductIcon(item.name, item.category)
                    }
                }
            }
        }
        if (state.recentlyBought.isNotEmpty()) {
            item(key = RECENT_KEY, span = FullWidth) {
                Text(
                    text = stringResource(R.string.shopping_recent_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .padding(top = spacing.md, start = spacing.xs)
                        .semantics { heading() }
                        .then(itemMotion()),
                )
            }
            items(state.recentlyBought, key = { entry -> "$RECENT_KEY:${entry.id}" }) { entry ->
                TavolaProductTile(
                    name = entry.name,
                    onClick = { actions.onRecentAdd(entry.id) },
                    onLongClick = null,
                    muted = true,
                    onClickLabel = stringResource(R.string.shopping_recent_add),
                    modifier = itemMotion(),
                ) {
                    ProductIcon(entry.name, entry.category)
                }
            }
        }
    }
}

/** The title of a category: how many items it holds, and a tap opens or closes it. */
@Composable
private fun LazyGridItemScope.CategoryHeader(section: ShoppingSection, expanded: Boolean, onToggleClick: () -> Unit) {
    val label = stringResource(section.category.labelRes)
    TavolaShoppingCategoryHeader(
        label = label,
        icon = section.category.icon,
        count = section.items.size,
        expanded = expanded,
        onToggleClick = onToggleClick,
        toggleLabel = stringResource(if (expanded) R.string.shopping_category_collapse else R.string.shopping_category_expand, label),
        modifier = Modifier
            .padding(top = TavolaTheme.spacing.md)
            .then(itemMotion()),
    )
}

/** How an item of the grid enters, leaves and moves: fade with the effects spring, placement with the spatial one. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun LazyGridItemScope.itemMotion(): Modifier {
    val motion = MaterialTheme.motionScheme
    return Modifier.animateItem(
        fadeInSpec = motion.defaultEffectsSpec(),
        placementSpec = motion.defaultSpatialSpec(),
        fadeOutSpec = motion.fastEffectsSpec(),
    )
}
