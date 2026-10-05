package com.example.myappagent

import android.content.Intent
import android.os.Bundle
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.RecyclerView
import com.example.myappagent.model.RecipeRepository
import com.example.myappagent.model.RecipeSummary
import kotlinx.coroutines.launch

class FavoritesActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val repository = RecipeRepository(this)
        val root = page("Избранное", true)
        val hint = TextView(this).apply { text = "Смахните карточку, чтобы удалить"; setPadding(dp(16), dp(12), 0, dp(6)) }
        root.addView(hint)
        val adapter = RecipeAdapter { startActivity(Intent(this, DetailActivity::class.java).putExtra("recipe_id", it.id)) }
        val list = recipeList(adapter)
        root.addView(list, LinearLayout.LayoutParams(-1, 0, 1f))
        lifecycleScope.launch { repository.favorites.collect { saved ->
            adapter.items = saved.map { RecipeSummary(it.id, it.title, it.image, it.minutes) }
            hint.text = if (saved.isEmpty()) "Пока нет сохранённых рецептов" else "Смахните карточку, чтобы удалить"
        } }
        ItemTouchHelper(object : ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT or ItemTouchHelper.RIGHT) {
            override fun onMove(r: RecyclerView, a: RecyclerView.ViewHolder, b: RecyclerView.ViewHolder) = false
            override fun onSwiped(holder: RecyclerView.ViewHolder, direction: Int) {
                val id = adapter.items.getOrNull(holder.bindingAdapterPosition)?.id ?: return
                lifecycleScope.launch { repository.removeFavorite(id) }
            }
        }).attachToRecyclerView(list)
    }
}
