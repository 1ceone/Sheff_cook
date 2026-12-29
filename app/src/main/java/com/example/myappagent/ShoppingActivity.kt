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
import com.example.myappagent.model.ShoppingRules

class ShoppingActivity : AppCompatActivity() {
    private var items: List<ShoppingItem> = emptyList()
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val repository = RecipeRepository(this)
        val root = page("Список покупок", true)
        val toolbar = root.tag as MaterialToolbar
        val share = toolbar.menu.add("Поделиться").apply {
            setShowAsAction(MenuItem.SHOW_AS_ACTION_IF_ROOM)
            isEnabled = false
        }
        toolbar.setOnMenuItemClickListener {
            val text = items.joinToString("\n", "Список покупок:\n") { item ->
                "${if (item.checked) "☑" else "☐"} ${ShoppingRules.label(item)}"
            }
            startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, text) }, "Поделиться списком")); true
        }
        val scroll = ScrollView(this)
        val column = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(12), dp(16), dp(12)) }
        scroll.addView(column)
        root.addView(scroll)
        lifecycleScope.launch { repository.shopping.collect { current ->
            items = current
            share.isEnabled = current.isNotEmpty()
            toolbar.subtitle = if (current.isEmpty()) null else "Куплено ${current.count { it.checked }} из ${current.size}"
            column.removeAllViews()
            if (current.isEmpty()) column.addView(TextView(this@ShoppingActivity).apply { text = "Добавьте продукты из карточки рецепта"; textSize = 17f })
            current.forEach { item ->
                val row = LinearLayout(this@ShoppingActivity)
                val box = CheckBox(this@ShoppingActivity).apply {
                    text = ShoppingRules.label(item)
                    minimumHeight = dp(56)
                    isChecked = item.checked
                    setOnCheckedChangeListener { _, checked -> lifecycleScope.launch { repository.setChecked(item, checked) } }
                }
                row.addView(box, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
                row.addView(Button(this@ShoppingActivity).apply {
                    text = "×"; contentDescription = "Удалить ${item.name}"
                    setOnClickListener { lifecycleScope.launch { repository.removeItem(item) } }
                }, LinearLayout.LayoutParams(dp(56), dp(56)))
                column.addView(row)
            }
        } }
    }
}
