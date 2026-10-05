package com.example.myappagent.model

import com.squareup.moshi.Json

data class RecipeSummary(
    val id: Int,
    val title: String,
    val image: String? = null,
    val readyInMinutes: Int? = null
)

data class SearchResponse(val results: List<RecipeSummary> = emptyList())

data class Ingredient(
    val id: Int? = null,
    val name: String? = null,
    val original: String? = null,
    val amount: Double? = null,
    val unit: String? = null
)

data class InstructionStep(val number: Int? = null, val step: String? = null)
data class AnalyzedInstruction(val steps: List<InstructionStep> = emptyList())
data class Nutrient(val name: String, val amount: Double, val unit: String? = null)
data class Nutrition(val nutrients: List<Nutrient> = emptyList())

data class RecipeDetail(
    val id: Int,
    val title: String,
    val image: String? = null,
    val readyInMinutes: Int? = null,
    val sourceUrl: String? = null,
    val extendedIngredients: List<Ingredient> = emptyList(),
    val analyzedInstructions: List<AnalyzedInstruction> = emptyList(),
    val instructions: String? = null,
    val nutrition: Nutrition? = null
)

data class RandomResponse(val recipes: List<RecipeDetail> = emptyList())
