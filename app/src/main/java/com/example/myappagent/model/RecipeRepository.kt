package com.example.myappagent.model

import android.content.Context
import androidx.room.withTransaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class RecipeRepository(context: Context) {
    private val database = AppDatabase.get(context)
    private val dao = database.dao()
    val favorites = dao.favorites()
    val shopping = dao.shopping()
    // Retrofit builds converters synchronously before the first suspend call.
    suspend fun search(query: String, diet: String?) = withContext(Dispatchers.IO) {
        RecipeNetwork.api.search(query, diet).results
    }

    suspend fun ingredients(text: String, diet: String?) = withContext(Dispatchers.IO) {
        if (diet == null) RecipeNetwork.api.byIngredients(text)
        else RecipeNetwork.api.search("", diet, ingredients = text).results
    }

    suspend fun detail(id: Int) = withContext(Dispatchers.IO) {
        favorite(id)?.let(::decode) ?: RecipeNetwork.api.detail(id)
    }
    suspend fun favorite(id: Int) = dao.favorite(id)
    suspend fun save(recipe: RecipeDetail) = withContext(Dispatchers.IO) {
        val json = RecipeNetwork.moshi.adapter(RecipeDetail::class.java).toJson(recipe)
        dao.save(FavoriteRecipe(recipe.id, recipe.title, recipe.image, recipe.readyInMinutes, json))
    }
    suspend fun removeFavorite(id: Int) = dao.deleteFavorite(id)
    private fun decode(favorite: FavoriteRecipe): RecipeDetail? =
        RecipeNetwork.moshi.adapter(RecipeDetail::class.java).fromJson(favorite.detailJson)
    suspend fun addIngredients(recipe: RecipeDetail) = database.withTransaction {
        recipe.extendedIngredients.forEach { ingredient ->
            val name = ShoppingRules.normalize(ingredient.name)
            val unit = ShoppingRules.normalize(ingredient.unit)
            val old = dao.shoppingItem(name, unit)
            ShoppingRules.merge(old, ingredient)?.let { dao.saveItem(it) }
        }
    }
    suspend fun setChecked(item: ShoppingItem, checked: Boolean) = dao.setChecked(item.name, item.unit, checked)
    suspend fun removeItem(item: ShoppingItem) = dao.deleteItem(item.name, item.unit)
}

