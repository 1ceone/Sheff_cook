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
    private lateinit var search: SearchView
    private var submitted: String? = null
    private var products = false
    private var diet: String? = null
    private var searchJob: kotlinx.coroutines.Job? = null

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
        diet = savedInstanceState?.getString("diet")
        search = SearchView(this).apply {
            queryHint = "Блюдо на английском, например soup"
            isIconified = false
            setOnQueryTextListener(object : SearchView.OnQueryTextListener {
                override fun onQueryTextSubmit(query: String?): Boolean { runSearch(query.orEmpty(), products && query == submitted); clearFocus(); return true }
                override fun onQueryTextChange(newText: String?) = false
            })
        }
        root.addView(search)
        search.setQuery(savedInstanceState?.getString("input").orEmpty(), false)
        search.clearFocus()
        val chips = ChipGroup(this).apply { isSingleSelection = true; isSelectionRequired = true; setPadding(dp(12), 0, dp(12), 0) }
        listOf("Все" to null, "Вегетарианское" to "vegetarian", "Без глютена" to "gluten free", "Кетодиета" to "ketogenic",
            "Веганское" to "vegan").forEach { pair ->
            chips.addView(Chip(this).apply {
                text = pair.first; isCheckable = true; isChecked = pair.second == diet
                setOnClickListener {
                    diet = pair.second
                    val input = search.query.toString()
                    runSearch(input, products && input == submitted)
                }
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
                val input = EditText(this@MainActivity).apply { hint = "chicken, rice, tomato" }
                androidx.appcompat.app.AlertDialog.Builder(this@MainActivity).setTitle("Продукты через запятую")
                    .setMessage("Введите названия на английском")
                    .setView(input).setPositiveButton("Найти") { _, _ ->
                        val value = ingredientQuery(input.text.toString())
                        if (value.isNotBlank()) {
                            search.setQuery(value, false)
                            runSearch(value, true)
                        } else message("Укажите хотя бы один продукт")
                    }.setNegativeButton("Отмена", null).show()
            }
        }
        val holder = FrameLayout(this)
        holder.addView(fab, FrameLayout.LayoutParams(dp(56), dp(56), android.view.Gravity.END).apply { setMargins(0, 0, dp(20), dp(20)) })
        root.addView(holder, LinearLayout.LayoutParams(-1, dp(76)))
        if (BuildConfig.SPOONACULAR_API_KEY.isBlank()) status.text = "Добавьте SPOONACULAR_API_KEY в local.properties"
        savedInstanceState?.getString("submitted")?.let {
            runSearch(it, savedInstanceState.getBoolean("products"))
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString("input", search.query.toString())
        outState.putString("diet", diet)
        outState.putString("submitted", submitted)
        outState.putBoolean("products", products)
        super.onSaveInstanceState(outState)
    }

    private fun runSearch(query: String, byProducts: Boolean = false) {
        searchJob?.cancel()
        submitted = query.trim()
        products = byProducts && query.isNotBlank()
        adapter.items = emptyList()
        if (BuildConfig.SPOONACULAR_API_KEY.isBlank()) return
        searchJob = lifecycleScope.launch {
            status.text = "Ищем рецепты…"
            try {
                adapter.items = if (products) repository.ingredients(query.trim(), diet)
                    else repository.search(query.trim(), diet)
                status.text = if (adapter.itemCount == 0) "Ничего не найдено. Измените запрос"
                    else "Найдено: ${adapter.itemCount}"
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                status.text = errorText(e)
            }
        }
    }
    private fun openRecipe(id: Int) = startActivity(Intent(this, DetailActivity::class.java).putExtra("recipe_id", id))
}

internal fun ingredientQuery(input: String): String =
    input.split(',', ';', '\n').map { it.trim() }.filter { it.isNotEmpty() }
        .distinctBy { it.lowercase() }.joinToString(", ")

fun errorText(e: Exception): String = when (e) {
    is retrofit2.HttpException -> when (e.code()) {
        401, 403 -> "Проверьте ключ и права доступа к Spoonacular"
        402 -> "Проверьте остаток квоты Spoonacular"
        429 -> "Слишком много запросов. Повторите позже"
        in 500..599 -> "Сервис рецептов временно недоступен"
        else -> "Ошибка API: HTTP ${e.code()}"
    }
    is java.io.InterruptedIOException -> "Сервис долго не отвечает. Повторите запрос"
    is java.io.IOException -> "Проверьте подключение к интернету"
    else -> "Не удалось загрузить данные рецепта"
}

