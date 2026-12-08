package com.tavola.feature.recipes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tavola.domain.model.PlannedMeal
import com.tavola.domain.model.Recipe
import com.tavola.domain.model.WeekIngredients
import com.tavola.domain.model.WeekPlan
import com.tavola.domain.repository.CalendarRepository
import com.tavola.domain.repository.RecipeRepository
import com.tavola.domain.time.TodayProvider
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.datetime.LocalDate

/**
 * What the recipes planned for a week need from the shop: it reads the week of the calendar and the recipe book, takes the recipes of
 * the meals from today on (a day that is over is already cooked) and merges their ingredients. The calendar and the recipes are read
 * through their repositories, so the two features do not know each other.
 */
@HiltViewModel
class WeekIngredientsViewModel @Inject constructor(
    private val calendarRepository: CalendarRepository,
    private val recipeRepository: RecipeRepository,
    private val todayProvider: TodayProvider,
) : ViewModel() {
    private val weekStart = MutableStateFlow<LocalDate?>(null)
    private val retryCount = MutableStateFlow(0)

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<WeekIngredientsUiState> = combine(weekStart, retryCount) { start, _ -> start }
        .flatMapLatest { start ->
            if (start == null) {
                flowOf(WeekIngredientsUiState.Loading)
            } else {
                combine(calendarRepository.observeWeek(start), recipeRepository.observeRecipes()) { plan, recipes ->
                    stateOf(plan, recipes)
                }
                    .catch { emit(WeekIngredientsUiState.Error) }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), WeekIngredientsUiState.Loading)

    /** The week to read, or `null` to clear it so the next sheet starts from "loading" instead of flashing the previous one. */
    fun onWeek(start: LocalDate?) {
        weekStart.value = start
    }

    fun onRetryClick() = retryCount.update { count -> count + 1 }

    private fun stateOf(plan: WeekPlan, recipes: List<Recipe>): WeekIngredientsUiState {
        val today = todayProvider.today()
        val recipeById = recipes.associateBy { recipe -> recipe.id }
        // One list of ingredients per meal: a recipe planned for two meals is bought for twice. A recipe that was deleted is skipped.
        val perMeal = plan.days
            .filter { day -> day.date >= today }
            .flatMap { day -> listOf(day.lunch, day.dinner) }
            .filterIsInstance<PlannedMeal.FromRecipe>()
            .mapNotNull { meal -> recipeById[meal.recipe.recipeId]?.ingredients }
        val ingredients = WeekIngredients.merge(perMeal)
        return if (ingredients.isEmpty()) WeekIngredientsUiState.Empty else WeekIngredientsUiState.Success(ingredients, perMeal.size)
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
