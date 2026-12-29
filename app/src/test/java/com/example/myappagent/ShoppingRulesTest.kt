package com.example.myappagent
import com.example.myappagent.model.*
import org.junit.Assert.*
import org.junit.Test

class ShoppingRulesTest {
    @Test fun formatsFractionalAndUnknownQuantities() {
        val salt = ShoppingItem("salt", "g", 0.125)
        assertEquals("salt — 0,125 g", ShoppingRules.label(salt, java.util.Locale.FRANCE))
        assertEquals("salt", ShoppingRules.label(salt.copy(amount = 0.0)))
    }

    @Test fun keepsDifferentUnitsSeparate() {
        val cups = ShoppingItem("milk", "cups", 2.0)
        val ml = Ingredient(name = "milk", amount = 100.0, unit = "ml")
        assertEquals(ShoppingItem("milk", "ml", 100.0), ShoppingRules.merge(cups, ml))
    }

    @Test fun collapsesSpaces() {
        assertEquals("olive oil", ShoppingRules.normalize(" Olive \t Oil "))
    }

    @Test fun normalizesNames() { assertEquals("rice", ShoppingRules.normalize(" RICE ")) }
    @Test fun skipsUnnamed() { assertNull(ShoppingRules.merge(null, Ingredient(name=" "))) }
    @Test fun addsQuantities() { assertEquals(5.0, ShoppingRules.merge(ShoppingItem("rice","g",2.0), Ingredient(name="rice",amount=3.0,unit="g"))!!.amount, 0.0) }
    @Test fun rejectsInvalidAmount() { assertEquals(0.0, ShoppingRules.merge(null, Ingredient(name="rice",amount=Double.NaN))!!.amount, 0.0) }
    @Test fun newPurchaseResetsChecked() { assertFalse(ShoppingRules.merge(ShoppingItem("rice","g",2.0,true), Ingredient(name="rice",amount=1.0,unit="g"))!!.checked) }
}
