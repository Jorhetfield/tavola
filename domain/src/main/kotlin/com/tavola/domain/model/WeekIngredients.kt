package com.tavola.domain.model

/** An amount of one [unit]: the quantities of the same unit that a product is needed in, added up. */
data class IngredientAmount(val quantity: Double, val unit: IngredientUnit)

/**
 * A product to buy for the recipes of a week. [amounts] has one entry per unit, in the order the units first showed up ("400 g" and
 * "2 pieces"); it is empty when the recipes give no quantity at all (everything was "to taste").
 */
data class WeekIngredient(val name: String, val amounts: List<IngredientAmount>)

object WeekIngredients {
    /**
     * Merges the ingredients of the recipes planned for a week into one list: an ingredient that more than one recipe uses (names
     * compared by [ShoppingNames.same]) comes once, with the quantities of the same unit added up (a recipe planned twice counts
     * twice). Units are never converted, so "200 g" and "1 kg" stay two amounts. "To taste" and quantities that are missing add
     * nothing. The order is the one the ingredients first appear in, and the name is spelled as its first appearance.
     *
     * @param recipes the ingredients of each planned meal, one list per meal (the same recipe once for each time it is planned).
     */
    fun merge(recipes: List<List<Ingredient>>): List<WeekIngredient> {
        val merged = mutableListOf<WeekIngredient>()
        recipes.flatten()
            .filter { ingredient -> ingredient.name.isNotBlank() }
            .forEach { ingredient ->
                val name = ingredient.name.trim()
                val index = merged.indexOfFirst { known -> ShoppingNames.same(known.name, name) }
                val known = if (index >= 0) merged[index] else WeekIngredient(name, emptyList())
                val updated = known.copy(amounts = known.amounts.plusAmountOf(ingredient))
                if (index >= 0) merged[index] = updated else merged += updated
            }
        return merged
    }

    private fun List<IngredientAmount>.plusAmountOf(ingredient: Ingredient): List<IngredientAmount> {
        val quantity = ingredient.quantity
        if (ingredient.unit == IngredientUnit.ToTaste || quantity == null) return this
        val sameUnit = indexOfFirst { amount -> amount.unit == ingredient.unit }
        return if (sameUnit >= 0) {
            mapIndexed { index, amount -> if (index == sameUnit) amount.copy(quantity = amount.quantity + quantity) else amount }
        } else {
            this + IngredientAmount(quantity, ingredient.unit)
        }
    }
}
