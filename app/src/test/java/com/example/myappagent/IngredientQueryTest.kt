package com.example.myappagent

import org.junit.Assert.assertEquals
import org.junit.Test

class IngredientQueryTest {
    @Test fun acceptsPastedList() {
        assertEquals("Rice, egg", ingredientQuery(" Rice, rice;\negg,,"))
    }

    @Test fun ignoresEmptyProducts() {
        assertEquals("", ingredientQuery(" , ;\n"))
    }
}
