package com.tavola.feature.recipes

import android.content.res.Resources
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tavola.core.designsystem.loading.TavolaLoadingIndicator
import com.tavola.core.designsystem.theme.TavolaTheme
import com.tavola.domain.model.Ingredient
import com.tavola.domain.model.IngredientAmount
import com.tavola.domain.model.ShoppingCandidate
import com.tavola.domain.model.WeekIngredient
import java.util.Locale
import kotlinx.datetime.LocalDate

private val MessageMinHeight = 200.dp
private const val AMOUNT_SEPARATOR = " + "

/**
 * The content of the sheet that offers the ingredients of the recipes planned for the week that starts on [weekStart], to put on the
 * shopping list. Once they are known it hands them to [addToShopping] (the sheet of the shopping list, which `:app` provides), so
 * this module does not know it. [onClose] is called with how many things were added (0 if there was nothing to add).
 */
@Composable
fun WeekIngredientsSheetContent(
    weekStart: LocalDate,
    onClose: (added: Int) -> Unit,
    addToShopping: AddToShoppingSlot,
    modifier: Modifier = Modifier,
    viewModel: WeekIngredientsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(weekStart) { viewModel.onWeek(weekStart) }
    DisposableEffect(viewModel) { onDispose { viewModel.onWeek(null) } }
    WeekIngredientsContent(state, onClose, viewModel::onRetryClick, addToShopping, modifier)
}

/** Stateless part of the sheet: it receives the state, so it can be previewed and tested. */
@Composable
fun WeekIngredientsContent(
    state: WeekIngredientsUiState,
    onClose: (added: Int) -> Unit,
    onRetryClick: () -> Unit,
    addToShopping: AddToShoppingSlot,
    modifier: Modifier = Modifier,
) {
    when (state) {
        WeekIngredientsUiState.Loading -> MessageBox(modifier) { TavolaLoadingIndicator() }

        WeekIngredientsUiState.Error -> MessageBox(modifier) {
            MessageWithAction(stringResource(R.string.recipe_week_error), stringResource(R.string.recipe_week_retry), onRetryClick)
        }

        WeekIngredientsUiState.Empty -> MessageBox(modifier) {
            MessageWithAction(stringResource(R.string.recipe_week_empty), stringResource(R.string.recipe_week_close)) { onClose(0) }
        }

        is WeekIngredientsUiState.Success -> {
            val resources = LocalResources.current
            val locale = rememberLocale()
            val candidates = remember(state, locale) { state.ingredients.map { ingredient -> ingredient.toCandidate(locale, resources) } }
            addToShopping(candidates, onClose)
        }
    }
}

@Composable
private fun MessageBox(modifier: Modifier, content: @Composable () -> Unit) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = MessageMinHeight)
            .padding(TavolaTheme.spacing.lg),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

private fun WeekIngredient.toCandidate(locale: Locale, resources: Resources): ShoppingCandidate = toCandidate { amount ->
    ingredientAmount(Ingredient(name, amount.quantity, amount.unit), locale, resources).orEmpty()
}

/** The ingredient as something to buy: its amounts written by [format] and joined ("400 g + 2 units"), or no quantity if it has none. */
internal fun WeekIngredient.toCandidate(format: (IngredientAmount) -> String): ShoppingCandidate {
    val quantity = amounts.map(format).filter { text -> text.isNotBlank() }.joinToString(AMOUNT_SEPARATOR)
    return ShoppingCandidate(name = name, quantity = quantity.ifEmpty { null })
}
