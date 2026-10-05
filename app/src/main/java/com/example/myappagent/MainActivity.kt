package com.example.myappagent

import android.content.Intent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.os.Bundle
import android.view.MenuItem
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.myappagent.model.RecipeRepository
import com.example.myappagent.widget.RecipeWidgetProvider
import androidx.work.WorkManager
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.floatingactionbutton.FloatingActionButton
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {
    private lateinit var repository: RecipeRepository
    private lateinit var status: TextView
    private val adapter = RecipeAdapter { openRecipe(it.id) }
    private var diet: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        repository = RecipeRepository(this)
        if (AppWidgetManager.getInstance(this).getAppWidgetIds(ComponentName(this, RecipeWidgetProvider::class.java)).isEmpty()) {
            WorkManager.getInstance(this).cancelUniqueWork("daily_recipe")
        }
        val root = page("Домашний шеф-повар")
        val toolbar = root.tag as MaterialToolbar
        toolbar.menu.add("Избранное").setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS)
        toolbar.menu.add("Покупки").setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS)
        toolbar.setOnMenuItemClickListener {
            startActivity(Intent(this, if (it.title == "Покупки") ShoppingActivity::class.java else FavoritesActivity::class.java)); true
        }
        val search = SearchView(this).apply {
            queryHint = "Название блюда или продукт"
            isIconified = false
            setOnQueryTextListener(object : SearchView.OnQueryTextListener {
                override fun onQueryTextSubmit(query: String?): Boolean { runSearch(query.orEmpty()); clearFocus(); return true }
                override fun onQueryTextChange(newText: String?) = false
            })
        }
        root.addView(search)
        val chips = ChipGroup(this).apply { isSingleSelection = true; setPadding(dp(12), 0, dp(12), 0) }
        listOf("Все" to null, "Вегетарианское" to "vegetarian", "Без глютена" to "gluten free", "Кетодиета" to "ketogenic").forEachIndexed { index, pair ->
            chips.addView(Chip(this).apply {
                text = pair.first; isCheckable = true; isChecked = index == 0
                setOnClickListener { diet = pair.second; runSearch(search.query.toString()) }
            })
        }
        root.addView(chips)
        status = TextView(this).apply { text = "Введите запрос или найдите блюда по ингредиентам"; setPadding(dp(16), dp(8), dp(16), dp(8)) }
        root.addView(status)
        root.addView(recipeList(adapter), LinearLayout.LayoutParams(-1, 0, 1f))
        val fab = FloatingActionButton(this).apply {
            contentDescription = "Поиск по ингредиентам"
            setImageResource(android.R.drawable.ic_menu_search)
            setOnClickListener {
                val input = EditText(this@MainActivity).apply { hint = "курица, рис, помидор" }
                androidx.appcompat.app.AlertDialog.Builder(this@MainActivity).setTitle("Продукты через запятую")
                    .setView(input).setPositiveButton("Найти") { _, _ ->
                        val value = input.text.toString().trim()
                        if (value.isNotEmpty()) lifecycleScope.launch {
                            status.text = "Ищем по ингредиентам…"
                            try { adapter.items = repository.ingredients(value); status.text = "Найдено: ${adapter.itemCount}" }
                            catch (e: Exception) { status.text = errorText(e) }
                        }
                    }.setNegativeButton("Отмена", null).show()
            }
        }
        val holder = FrameLayout(this)
        holder.addView(fab, FrameLayout.LayoutParams(dp(56), dp(56), android.view.Gravity.END).apply { setMargins(0, 0, dp(20), dp(20)) })
        root.addView(holder, LinearLayout.LayoutParams(-1, dp(76)))
        if (BuildConfig.SPOONACULAR_API_KEY.isBlank()) status.text = "Добавьте SPOONACULAR_API_KEY в local.properties"
    }

    private fun runSearch(query: String) {
        lifecycleScope.launch {
            status.text = "Ищем рецепты…"
            try { adapter.items = repository.search(query.trim(), diet); status.text = "Найдено: ${adapter.itemCount}" }
            catch (e: Exception) { status.text = errorText(e) }
        }
    }
    private fun openRecipe(id: Int) = startActivity(Intent(this, DetailActivity::class.java).putExtra("recipe_id", id))
}

fun errorText(e: Exception): String = when (e) {
    is retrofit2.HttpException -> "Ошибка API: HTTP ${e.code()}"
    else -> "Не удалось загрузить данные. Проверьте интернет и ключ API."
}
