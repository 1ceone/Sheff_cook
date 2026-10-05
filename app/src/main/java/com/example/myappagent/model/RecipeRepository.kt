package com.example.myappagent.model

import android.content.Context

class RecipeRepository(context: Context) {
    private val dao = AppDatabase.get(context).dao()
    val favorites = dao.favorites()
    val shopping = dao.shopping()
    suspend fun search(query: String, diet: String?) = RecipeNetwork.api.search(query, diet).results
    suspend fun ingredients(text: String) = RecipeNetwork.api.byIngredients(text)
    suspend fun detail(id: Int) = RecipeNetwork.api.detail(id)
    suspend fun favorite(id: Int) = dao.favorite(id)
    suspend fun save(recipe: RecipeDetail) {
        val json = RecipeNetwork.moshi.adapter(RecipeDetail::class.java).toJson(recipe)
        dao.save(FavoriteRecipe(recipe.id, recipe.title, recipe.image, recipe.readyInMinutes, json))
    }
    suspend fun removeFavorite(id: Int) = dao.deleteFavorite(id)
    fun decode(favorite: FavoriteRecipe): RecipeDetail? =
        RecipeNetwork.moshi.adapter(RecipeDetail::class.java).fromJson(favorite.detailJson)
    suspend fun addIngredients(recipe: RecipeDetail) {
        recipe.extendedIngredients.forEach { ingredient ->
            val name = ingredient.name?.trim()?.lowercase().orEmpty()
            if (name.isNotEmpty()) {
                val unit = ingredient.unit?.trim().orEmpty()
                val old = dao.shoppingItem(name, unit)
                dao.saveItem(ShoppingItem(name, unit, (old?.amount ?: 0.0) + (ingredient.amount ?: 0.0)))
            }
        }
    }
    suspend fun setChecked(item: ShoppingItem, checked: Boolean) = dao.saveItem(item.copy(checked = checked))
    suspend fun removeItem(item: ShoppingItem) = dao.deleteItem(item.name, item.unit)
}
