package com.example.myappagent

import android.content.Intent
import android.os.Bundle
import android.view.MenuItem
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.myappagent.model.RecipeRepository
import com.example.myappagent.model.ShoppingItem
import com.google.android.material.appbar.MaterialToolbar
import kotlinx.coroutines.launch
import java.util.Locale

class ShoppingActivity : AppCompatActivity() {
    private var items: List<ShoppingItem> = emptyList()
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val repository = RecipeRepository(this)
        val root = page("Список покупок", true)
        val toolbar = root.tag as MaterialToolbar
        toolbar.menu.add("Поделиться").setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS)
        toolbar.setOnMenuItemClickListener {
            val text = items.joinToString("\n", "Список покупок:\n") { item ->
                "${if (item.checked) "☑" else "☐"} ${item.name} — ${String.format(Locale.getDefault(), "%.1f", item.amount)} ${item.unit}"
            }
            startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, text) }, "Поделиться списком")); true
        }
        val scroll = ScrollView(this)
        val column = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(12), dp(16), dp(12)) }
        scroll.addView(column)
        root.addView(scroll)
        lifecycleScope.launch { repository.shopping.collect { current ->
            items = current
            column.removeAllViews()
            if (current.isEmpty()) column.addView(TextView(this@ShoppingActivity).apply { text = "Добавьте продукты из карточки рецепта"; textSize = 17f })
            current.forEach { item ->
                val row = LinearLayout(this@ShoppingActivity)
                val box = CheckBox(this@ShoppingActivity).apply {
                    text = "${item.name} — ${String.format(Locale.getDefault(), "%.1f", item.amount)} ${item.unit}"
                    isChecked = item.checked
                    setOnCheckedChangeListener { _, checked -> lifecycleScope.launch { repository.setChecked(item, checked) } }
                }
                row.addView(box, LinearLayout.LayoutParams(0, dp(56), 1f))
                row.addView(Button(this@ShoppingActivity).apply {
                    text = "×"; contentDescription = "Удалить ${item.name}"
                    setOnClickListener { lifecycleScope.launch { repository.removeItem(item) } }
                }, LinearLayout.LayoutParams(dp(56), dp(56)))
                column.addView(row)
            }
        } }
    }
}
