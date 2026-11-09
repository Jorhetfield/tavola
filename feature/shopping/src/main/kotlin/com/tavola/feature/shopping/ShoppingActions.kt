package com.tavola.feature.shopping

import com.tavola.domain.model.ShoppingCategory

/** Everything the shopping list can ask of its ViewModel. Does nothing by default (previews and screenshots). */
data class ShoppingActions(
    val onDraftNameChange: (text: String) -> Unit = {},
    val onDraftQuantityChange: (text: String) -> Unit = {},
    val onDraftCategoryPick: (category: ShoppingCategory) -> Unit = {},
    val onAddClick: () -> Unit = {},
    val onAddSheetDismiss: () -> Unit = {},
    val onItemBuy: (itemId: String) -> Unit = {},
    val onItemEdit: (itemId: String) -> Unit = {},
    val onEditQuantityChange: (text: String) -> Unit = {},
    val onEditCategoryPick: (category: ShoppingCategory) -> Unit = {},
    val onEditSave: () -> Unit = {},
    val onEditRemove: () -> Unit = {},
    val onEditDismiss: () -> Unit = {},
    val onRecentAdd: (entryId: String) -> Unit = {},
    val onCategoryToggle: (category: ShoppingCategory) -> Unit = {},
    val onRemoveUndo: () -> Unit = {},
    val onRemovedShown: () -> Unit = {},
    val onRetryClick: () -> Unit = {},
)
