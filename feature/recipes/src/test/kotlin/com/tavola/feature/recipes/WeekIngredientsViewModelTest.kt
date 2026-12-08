package com.tavola.feature.recipes

import app.cash.turbine.test
import com.tavola.core.testing.fake.FakeCalendarRepository
import com.tavola.core.testing.fake.FakeRecipeRepository
import com.tavola.core.testing.fake.FixedTodayProvider
import com.tavola.core.testing.rule.MainDispatcherExtension
import com.tavola.domain.model.DayPlan
import com.tavola.domain.model.Ingredient
import com.tavola.domain.model.IngredientAmount
import com.tavola.domain.model.IngredientUnit
import com.tavola.domain.model.PlannedMeal
import com.tavola.domain.model.Recipe
import com.tavola.domain.model.ShoppingCandidate
import com.tavola.domain.model.WeekIngredient
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

class WeekIngredientsViewModelTest {
    @JvmField
    @RegisterExtension
    val mainDispatcher = MainDispatcherExtension()

    private val monday = LocalDate(2026, 10, 19)
    private val tuesday = LocalDate(2026, 10, 20)
    private val wednesday = LocalDate(2026, 10, 21)
    private val today = FixedTodayProvider(wednesday)

    private val paella = Recipe(
        "paella",
        "Paella",
        ingredients = listOf(Ingredient("Arroz", 400.0, IngredientUnit.Gram), Ingredient("Sal", null, IngredientUnit.ToTaste)),
    )
    private val risotto = Recipe("risotto", "Risotto", ingredients = listOf(Ingredient("arroz", 300.0, IngredientUnit.Gram)))

    private fun mealOf(recipe: Recipe) = PlannedMeal.FromRecipe(recipe.toRef())

    private fun viewModel(days: List<DayPlan>, recipes: List<Recipe> = listOf(paella, risotto)) =
        WeekIngredientsViewModel(FakeCalendarRepository(days), FakeRecipeRepository(recipes), today)

    @Test
    fun `it starts loading and stays so until a week is given`() = runTest {
        viewModel(emptyList()).uiState.test {
            assertEquals(WeekIngredientsUiState.Loading, awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `it merges the ingredients of the recipes planned from today on`() = runTest {
        val viewModel =
            viewModel(listOf(DayPlan(wednesday, lunch = mealOf(paella)), DayPlan(LocalDate(2026, 10, 22), dinner = mealOf(risotto))))
        viewModel.uiState.test {
            awaitItem()

            viewModel.onWeek(monday)

            val state = awaitItem() as WeekIngredientsUiState.Success
            assertEquals(2, state.mealCount)
            assertEquals(
                listOf(WeekIngredient("Arroz", listOf(IngredientAmount(700.0, IngredientUnit.Gram))), WeekIngredient("Sal", emptyList())),
                state.ingredients,
            )
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `a day that is over is left out, because it is already cooked`() = runTest {
        val viewModel = viewModel(listOf(DayPlan(monday, lunch = mealOf(paella)), DayPlan(tuesday, dinner = mealOf(risotto))))
        viewModel.uiState.test {
            awaitItem()

            viewModel.onWeek(monday)

            assertEquals(WeekIngredientsUiState.Empty, awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `a recipe planned for two meals counts twice`() = runTest {
        val viewModel = viewModel(listOf(DayPlan(wednesday, lunch = mealOf(paella), dinner = mealOf(paella))))
        viewModel.uiState.test {
            awaitItem()

            viewModel.onWeek(monday)

            val state = awaitItem() as WeekIngredientsUiState.Success
            assertEquals(2, state.mealCount)
            assertEquals(800.0, state.ingredients.first().amounts.single().quantity)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `quick meals and recipes that were deleted add nothing`() = runTest {
        val deleted = Recipe("gone", "Gone", ingredients = listOf(Ingredient("Pan", 1.0, IngredientUnit.Piece)))
        val viewModel = viewModel(
            listOf(DayPlan(wednesday, lunch = PlannedMeal.Quick("Sobras"), dinner = mealOf(deleted))),
            recipes = listOf(paella),
        )
        viewModel.uiState.test {
            awaitItem()

            viewModel.onWeek(monday)

            assertEquals(WeekIngredientsUiState.Empty, awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `clearing the week goes back to loading`() = runTest {
        val viewModel = viewModel(listOf(DayPlan(wednesday, lunch = mealOf(paella))))
        viewModel.uiState.test {
            awaitItem()
            viewModel.onWeek(monday)
            assertTrue(awaitItem() is WeekIngredientsUiState.Success)

            viewModel.onWeek(null)

            assertEquals(WeekIngredientsUiState.Loading, awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `the amounts of an ingredient are written and joined, and none means no quantity`() {
        val rice =
            WeekIngredient("Arroz", listOf(IngredientAmount(400.0, IngredientUnit.Gram), IngredientAmount(2.0, IngredientUnit.Piece)))

        val candidate = rice.toCandidate { amount -> "${amount.quantity.toInt()} ${amount.unit}" }

        assertEquals(ShoppingCandidate("Arroz", "400 Gram + 2 Piece"), candidate)
        assertEquals(null, WeekIngredient("Sal", emptyList()).toCandidate { "x" }.quantity)
    }
}
