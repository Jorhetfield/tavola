package com.tavola.feature.recipes

import androidx.compose.runtime.Immutable
import com.tavola.domain.model.WeekIngredient

sealed interface WeekIngredientsUiState {
    data object Loading : WeekIngredientsUiState

    data object Error : WeekIngredientsUiState

    /** No recipe is planned for the rest of the week (or the ones that are have no ingredients), so there is nothing to offer. */
    data object Empty : WeekIngredientsUiState

    /**
     * @property ingredients what the recipes planned from today to the end of the week need, merged (see `WeekIngredients`).
     * @property mealCount how many meals with a recipe they come from, a recipe planned twice counting twice.
     */
    @Immutable
    data class Success(val ingredients: List<WeekIngredient>, val mealCount: Int) : WeekIngredientsUiState
}
