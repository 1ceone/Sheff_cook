package com.example.myappagent.model

import java.util.Locale

object ShoppingRules {
    private val spaces = Regex("\\s+")
    fun normalize(value: String?) = value.orEmpty().trim().replace(spaces, " ").lowercase(Locale.ROOT)
    fun merge(old: ShoppingItem?, ingredient: Ingredient): ShoppingItem? {
        val name = normalize(ingredient.name)
        if (name.isBlank()) return null
        val amount = ingredient.amount?.takeIf { it.isFinite() && it >= 0 } ?: 0.0
        return ShoppingItem(name, normalize(ingredient.unit), (old?.amount ?: 0.0) + amount, false)
    }
}
