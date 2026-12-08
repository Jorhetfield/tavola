package com.tavola.domain.model

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ShoppingQuantityParserTest {
    private fun parse(text: String) = ShoppingQuantityParser.parse(text)

    @Test
    fun `a plain name has no quantity`() {
        assertEquals(ParsedShoppingText("Pollo asado", null), parse("Pollo asado"))
    }

    @Test
    fun `a trailing number with a unit is the quantity`() {
        assertEquals(ParsedShoppingText("Chicken", "1 kg"), parse("Chicken 1 kg"))
        assertEquals(ParsedShoppingText("Leche", "2 l"), parse("Leche 2l"))
        assertEquals(ParsedShoppingText("Harina", "500 g"), parse("  Harina   500g "))
    }

    @Test
    fun `a leading number is the quantity, with or without a unit`() {
        assertEquals(ParsedShoppingText("milk", "2"), parse("2 milk"))
        assertEquals(ParsedShoppingText("pollo", "1 kg"), parse("1 kg pollo"))
        assertEquals(ParsedShoppingText("leche", "2 l"), parse("2 l de leche"))
        assertEquals(ParsedShoppingText("flour", "500 g"), parse("500g of flour"))
    }

    @Test
    fun `a decimal comma or point is kept`() {
        assertEquals(ParsedShoppingText("Tomates", "1,5 kg"), parse("Tomates 1,5 kg"))
        assertEquals(ParsedShoppingText("tomatoes", "1.5 kg"), parse("1.5 kg tomatoes"))
    }

    @Test
    fun `the unit is not taken from the start of a word`() {
        assertEquals(ParsedShoppingText("gambas", "2"), parse("2 gambas"))
        assertEquals(ParsedShoppingText("Lata de atún", null), parse("Lata de atún"))
    }

    @Test
    fun `a number that is part of the name stays in the name`() {
        assertEquals(ParsedShoppingText("7up", null), parse("7up"))
        assertEquals(ParsedShoppingText("Vitamina B12", null), parse("Vitamina B12"))
        assertEquals(ParsedShoppingText("Pack 6 cervezas", null), parse("Pack 6 cervezas"))
        assertEquals(ParsedShoppingText("Pañales talla 3", null), parse("Pañales talla 3"))
        assertEquals(ParsedShoppingText("Vitamina 12", null), parse("Vitamina 12"))
    }

    @Test
    fun `a text that is only a number or a quantity is left as it is`() {
        assertEquals(ParsedShoppingText("2", null), parse("2"))
        assertEquals(ParsedShoppingText("2 kg", null), parse("2 kg"))
    }

    @Test
    fun `a blank text gives a blank name`() {
        assertEquals(ParsedShoppingText("", null), parse("   "))
    }
}
