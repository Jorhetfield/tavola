package com.tavola.domain.model

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class WeekIngredientsTest {
    private val rice = Ingredient("Arroz", 400.0, IngredientUnit.Gram)
    private val salt = Ingredient("Sal", null, IngredientUnit.ToTaste)

    @Test
    fun `no recipes give no ingredients`() {
        assertTrue(WeekIngredients.merge(emptyList()).isEmpty())
        assertTrue(WeekIngredients.merge(listOf(emptyList())).isEmpty())
    }

    @Test
    fun `an ingredient that two recipes use comes once with the quantities added up`() {
        val merged = WeekIngredients.merge(listOf(listOf(rice), listOf(Ingredient("arroz", 200.0, IngredientUnit.Gram))))

        assertEquals(listOf(WeekIngredient("Arroz", listOf(IngredientAmount(600.0, IngredientUnit.Gram)))), merged)
    }

    @Test
    fun `a recipe planned twice counts twice`() {
        val merged = WeekIngredients.merge(listOf(listOf(rice), listOf(rice)))

        assertEquals(800.0, merged.single().amounts.single().quantity)
    }

    @Test
    fun `different units are kept apart and never converted`() {
        val merged = WeekIngredients.merge(listOf(listOf(rice), listOf(Ingredient("Arroz", 1.0, IngredientUnit.Kilogram))))

        assertEquals(
            listOf(IngredientAmount(400.0, IngredientUnit.Gram), IngredientAmount(1.0, IngredientUnit.Kilogram)),
            merged.single().amounts,
        )
    }

    @Test
    fun `a plural and an accent are the same ingredient`() {
        val merged = WeekIngredients.merge(
            listOf(listOf(Ingredient("Limón", 1.0, IngredientUnit.Piece)), listOf(Ingredient("limones", 2.0, IngredientUnit.Piece))),
        )

        assertEquals(listOf(WeekIngredient("Limón", listOf(IngredientAmount(3.0, IngredientUnit.Piece)))), merged)
    }

    @Test
    fun `to taste adds no amount, and an ingredient that is only to taste has none`() {
        val merged = WeekIngredients.merge(listOf(listOf(salt, rice), listOf(Ingredient("Sal", 1.0, IngredientUnit.Pinch))))

        assertEquals(listOf(IngredientAmount(1.0, IngredientUnit.Pinch)), merged.first { ingredient -> ingredient.name == "Sal" }.amounts)
        assertTrue(WeekIngredients.merge(listOf(listOf(salt))).single().amounts.isEmpty())
    }

    @Test
    fun `a unit with no quantity adds nothing`() {
        val merged = WeekIngredients.merge(listOf(listOf(Ingredient("Pan", null, IngredientUnit.Piece))))

        assertTrue(merged.single().amounts.isEmpty())
    }

    @Test
    fun `the order is the one the ingredients first appear in and blank names are left out`() {
        val merged = WeekIngredients.merge(listOf(listOf(salt, Ingredient("  ", 1.0, IngredientUnit.Piece), rice), listOf(salt)))

        assertEquals(listOf("Sal", "Arroz"), merged.map { ingredient -> ingredient.name })
    }
}
