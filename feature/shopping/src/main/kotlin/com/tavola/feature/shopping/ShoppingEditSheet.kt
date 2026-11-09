package com.tavola.feature.shopping

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tavola.core.designsystem.field.TavolaTextField
import com.tavola.core.designsystem.sheet.TavolaModalBottomSheet
import com.tavola.core.designsystem.sheet.rememberSheetCloser
import com.tavola.core.designsystem.theme.TavolaTheme

private val TitleIconSize = 40.dp

/**
 * The bottom sheet that edits an item of the list (a long press on its tile): the quantity or note, the category, and taking it off
 * the list without buying it. Saving and removing hide the sheet with its animation first; swiping it away or tapping outside drops
 * what was typed.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ShoppingEditSheet(draft: EditItemDraft, actions: ShoppingActions) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val closeAndSave = rememberSheetCloser(sheetState, onClosed = actions.onEditSave)
    val closeAndRemove = rememberSheetCloser(sheetState, onClosed = actions.onEditRemove)
    TavolaModalBottomSheet(onDismissRequest = actions.onEditDismiss, sheetState = sheetState) {
        ShoppingEditSheetContent(draft, actions, onSaveClick = closeAndSave, onRemoveClick = closeAndRemove)
    }
}

/** Stateless content of the sheet: the product with its name, the quantity field, the category tiles and the two buttons. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ShoppingEditSheetContent(
    draft: EditItemDraft,
    actions: ShoppingActions,
    onSaveClick: () -> Unit,
    onRemoveClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = TavolaTheme.spacing
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(horizontal = spacing.lg)
            .padding(bottom = spacing.lg),
        verticalArrangement = Arrangement.spacedBy(spacing.md),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(spacing.md)) {
            ProductIcon(draft.name, draft.category, modifier = Modifier.size(TitleIconSize))
            Text(
                text = draft.name,
                style = MaterialTheme.typography.headlineSmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        TavolaTextField(
            value = draft.quantity,
            onValueChange = actions.onEditQuantityChange,
            label = stringResource(R.string.shopping_edit_quantity_label),
            modifier = Modifier.fillMaxWidth(),
            onImeAction = onSaveClick,
        )
        ShoppingCategoryGrid(selected = draft.category, onPick = actions.onEditCategoryPick)
        Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onRemoveClick) { Text(stringResource(R.string.shopping_edit_remove)) }
            Button(onClick = onSaveClick, shapes = ButtonDefaults.shapes(), modifier = Modifier.weight(1f)) {
                Icon(Icons.Rounded.Check, contentDescription = null)
                Text(text = stringResource(R.string.shopping_edit_save), modifier = Modifier.padding(start = spacing.sm))
            }
        }
    }
}
