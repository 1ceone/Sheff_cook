package com.example.myappagent.model

import android.content.Context
import androidx.room.withTransaction

class RecipeRepository(context: Context) {
    private val database = AppDatabase.get(context)
    private val dao = database.dao()
    val favorites = dao.favorites()
    val shopping = dao.shopping()
    suspend fun search(query: String, diet: String?) = RecipeNetwork.api.search(query, diet).results
    suspend fun ingredients(text: String, diet: String?) =
        if (diet == null) RecipeNetwork.api.byIngredients(text)
        else RecipeNetwork.api.search("", diet, ingredients = text).results
    suspend fun detail(id: Int) = RecipeNetwork.api.detail(id)
    suspend fun favorite(id: Int) = dao.favorite(id)
    suspend fun save(recipe: RecipeDetail) {
        val json = RecipeNetwork.moshi.adapter(RecipeDetail::class.java).toJson(recipe)
        dao.save(FavoriteRecipe(recipe.id, recipe.title, recipe.image, recipe.readyInMinutes, json))
    }
    suspend fun removeFavorite(id: Int) = dao.deleteFavorite(id)
    fun decode(favorite: FavoriteRecipe): RecipeDetail? =
        RecipeNetwork.moshi.adapter(RecipeDetail::class.java).fromJson(favorite.detailJson)
    suspend fun addIngredients(recipe: RecipeDetail) = database.withTransaction {
        recipe.extendedIngredients.forEach { ingredient ->
            val name = ShoppingRules.normalize(ingredient.name)
            val unit = ShoppingRules.normalize(ingredient.unit)
            val old = dao.shoppingItem(name, unit)
            ShoppingRules.merge(old, ingredient)?.let { dao.saveItem(it) }
        }
    }
    suspend fun setChecked(item: ShoppingItem, checked: Boolean) = dao.saveItem(item.copy(checked = checked))
    suspend fun removeItem(item: ShoppingItem) = dao.deleteItem(item.name, item.unit)
}

