package com.example.myappagent

import android.content.Intent
import android.os.Bundle
import androidx.core.text.HtmlCompat
import android.view.MenuItem
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import coil.load
import com.example.myappagent.model.RecipeDetail
import com.example.myappagent.model.RecipeRepository
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.tabs.TabLayout
import kotlinx.coroutines.launch
import java.util.Locale

class DetailActivity : AppCompatActivity() {
    private lateinit var repository: RecipeRepository
    private var recipe: RecipeDetail? = null
    private lateinit var root: LinearLayout
    private lateinit var scroll: ScrollView
    private lateinit var content: LinearLayout
    private lateinit var tabs: TabLayout
    private lateinit var toolbar: MaterialToolbar
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        repository = RecipeRepository(this)
        root = page("Рецепт", true)
        toolbar = root.tag as MaterialToolbar
        val photo = ImageView(this).apply { scaleType = ImageView.ScaleType.CENTER_CROP }
        root.addView(photo, LinearLayout.LayoutParams(-1, dp(if (resources.configuration.screenHeightDp < 500) 92 else 200)))
        tabs = TabLayout(this).apply {
            listOf("Ингредиенты", "Инструкции", "Питание").forEach { addTab(newTab().setText(it)) }
            addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
                override fun onTabSelected(tab: TabLayout.Tab) = showTab(tab.position)
                override fun onTabUnselected(tab: TabLayout.Tab) {}
                override fun onTabReselected(tab: TabLayout.Tab) {}
            })
        }
        root.addView(tabs)
        scroll = ScrollView(this)
        content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(18), dp(14), dp(18), dp(20)) }
        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        val id = intent.getIntExtra("recipe_id", -1)
        if (id < 0) { finish(); return }
        tabs.getTabAt(savedInstanceState?.getInt("tab") ?: 0)?.select()
        addLine("Загрузка рецепта…")
        lifecycleScope.launch {
            try { recipe = repository.detail(id) }
            catch (e: kotlinx.coroutines.CancellationException) { throw e }
            catch (e: Exception) {
                content.removeAllViews()
                addLine(errorText(e))
                return@launch
            }
            recipe?.let {
                toolbar.title = it.title
                photo.load(it.image)
                setupMenu(it)
                showTab(tabs.selectedTabPosition)
            }
        }
    }
    override fun onSaveInstanceState(outState: Bundle) {
        outState.putInt("tab", tabs.selectedTabPosition)
        super.onSaveInstanceState(outState)
    }

    private fun setupMenu(item: RecipeDetail) {
        toolbar.menu.clear()
        toolbar.menu.add("♡").setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS)
        toolbar.menu.add("Покупки").apply {
            isEnabled = item.extendedIngredients.any { !it.name.isNullOrBlank() }
            setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS)
        }
        toolbar.menu.add("Поделиться").setShowAsAction(MenuItem.SHOW_AS_ACTION_IF_ROOM)
        toolbar.setOnMenuItemClickListener { menu ->
            when (menu.title.toString()) {
                "♡", "♥" -> lifecycleScope.launch {
                    if (repository.favorite(item.id) == null) { repository.save(item); menu.title = "♥"; message("Сохранено в избранное") }
                    else { repository.removeFavorite(item.id); menu.title = "♡"; message("Удалено из избранного") }
                }
                "Покупки" -> lifecycleScope.launch { repository.addIngredients(item); message("Ингредиенты добавлены") }
                else -> {
                    val text = "${item.title}\n${item.sourceUrl ?: "https://spoonacular.com/recipes/${item.id}"}"
                    startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, text) }, "Поделиться рецептом"))
                }
            }; true
        }
        lifecycleScope.launch { if (repository.favorite(item.id) != null) toolbar.menu.getItem(0).title = "♥" }
    }
    private fun showTab(position: Int) {
        val item = recipe ?: return
        content.removeAllViews()
        scroll.scrollTo(0, 0)
        val heading = TextView(this).apply { text = "${item.title}  •  ${item.readyInMinutes ?: "—"} мин"; textSize = 20f }
        content.addView(heading)
        content.space(this)
        when (position) {
            0 -> {
                val lines = item.extendedIngredients.mapNotNull { ingredient ->
                    ingredient.original?.takeIf { it.isNotBlank() }
                        ?: ingredient.name?.takeIf { it.isNotBlank() }
                }
                if (lines.isEmpty()) addLine("Состав блюда не указан")
                lines.forEach { addLine("• $it") }
            }
            1 -> {
                val steps = item.analyzedInstructions.flatMap { it.steps }
                    .mapNotNull { it.step?.trim()?.takeIf(String::isNotEmpty) }
                if (steps.isNotEmpty()) steps.forEachIndexed { index, text -> addLine("${index + 1}. $text") }
                else addLine(HtmlCompat.fromHtml(item.instructions.orEmpty(), HtmlCompat.FROM_HTML_MODE_LEGACY).toString().ifBlank { "Инструкция отсутствует" })
            }
            else -> {
                val nutrients = item.nutrition?.nutrients.orEmpty()
                if (nutrients.isEmpty()) {
                    addLine("Нет данных о пищевой ценности")
                    return
                }
                fun number(name: String) = nutrients.firstOrNull { it.name.equals(name, true) }
                    ?.amount?.takeIf { it.isFinite() && it >= 0 }
                val macros = listOf(number("Protein"), number("Fat"), number("Carbohydrates"))
                val calories = number("Calories")
                if (calories != null) addLine("Калории: ${calories.format()} ккал")
                if (macros.all { it != null } && macros.any { (it ?: 0.0) > 0 }) {
                    val chart = MacroChart(this).apply { values = macros.filterNotNull().map { it.toFloat() } }
                    content.addView(chart, LinearLayout.LayoutParams(-1, dp(210)))
                }
                listOf("Белки", "Жиры", "Углеводы").zip(macros).forEach { (label, amount) ->
                    addLine("$label: " + (amount?.let { "${it.format()} г" } ?: "нет данных"))
                }
            }
        }
    }
    private fun addLine(value: String) {
        content.addView(TextView(this).apply { text = value; textSize = 16f; setPadding(0, dp(7), 0, dp(7)) })
    }
    private fun Double.format() = String.format(Locale.getDefault(), "%.1f", this)
}

