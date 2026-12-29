package com.example.myappagent
import com.example.myappagent.model.*
import org.junit.Assert.*
import org.junit.Test

class ShoppingRulesTest {
    @Test fun collapsesSpaces() {
        assertEquals("olive oil", ShoppingRules.normalize(" Olive \t Oil "))
    }

    @Test fun normalizesNames() { assertEquals("rice", ShoppingRules.normalize(" RICE ")) }
    @Test fun skipsUnnamed() { assertNull(ShoppingRules.merge(null, Ingredient(name=" "))) }
    @Test fun addsQuantities() { assertEquals(5.0, ShoppingRules.merge(ShoppingItem("rice","g",2.0), Ingredient(name="rice",amount=3.0,unit="g"))!!.amount, 0.0) }
    @Test fun rejectsInvalidAmount() { assertEquals(0.0, ShoppingRules.merge(null, Ingredient(name="rice",amount=Double.NaN))!!.amount, 0.0) }
    @Test fun newPurchaseResetsChecked() { assertFalse(ShoppingRules.merge(ShoppingItem("rice","g",2.0,true), Ingredient(name="rice",amount=1.0,unit="g"))!!.checked) }
}
