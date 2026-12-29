package com.example.myappagent.model

import java.util.Locale

object ShoppingRules {
    private val spaces = Regex("\\s+")
    fun normalize(value: String?) = value.orEmpty().trim().replace(spaces, " ").lowercase(Locale.ROOT)
    fun label(item: ShoppingItem, locale: Locale = Locale.getDefault()): String {
        if (item.amount <= 0 || !item.amount.isFinite()) return item.name
        val number = java.text.NumberFormat.getNumberInstance(locale).apply {
            maximumFractionDigits = 3
            isGroupingUsed = false
        }
        val quantity = if (item.amount < 0.001) "< " + number.format(0.001) else number.format(item.amount)
        return "${item.name} — $quantity ${item.unit}".trimEnd()
    }

    fun merge(old: ShoppingItem?, ingredient: Ingredient): ShoppingItem? {
        val name = normalize(ingredient.name)
        if (name.isBlank()) return null
        val amount = ingredient.amount?.takeIf { it.isFinite() && it >= 0 } ?: 0.0
        val unit = normalize(ingredient.unit)
        val previous = old?.takeIf { it.name == name && it.unit == unit }
        return ShoppingItem(name, unit, (previous?.amount ?: 0.0) + amount, false)
    }
}
