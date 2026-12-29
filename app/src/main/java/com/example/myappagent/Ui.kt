package com.example.myappagent

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.setPadding
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.example.myappagent.model.RecipeSummary
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.card.MaterialCardView
import kotlin.math.roundToInt

fun Context.dp(value: Int) = (value * resources.displayMetrics.density).roundToInt()

fun AppCompatActivity.page(title: String, back: Boolean = false): LinearLayout {
    val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
    val bar = MaterialToolbar(this).apply {
        this.title = title
        setBackgroundColor(0xFF28745A.toInt())
        setTitleTextColor(0xFFFFFFFF.toInt())
        if (back) {
            navigationContentDescription = "Назад"
            setNavigationIcon(androidx.appcompat.R.drawable.abc_ic_ab_back_material)
            setNavigationOnClickListener { finish() }
        }
    }
    root.addView(bar, LinearLayout.LayoutParams(-1, dp(56)))
    root.tag = bar
    setContentView(root)
    return root
}

fun LinearLayout.space(context: Context, height: Int = 12) {
    addView(View(context), LinearLayout.LayoutParams(1, context.dp(height)))
}

fun Context.message(text: String) = Toast.makeText(this, text, Toast.LENGTH_LONG).show()

class RecipeAdapter(private val onClick: (RecipeSummary) -> Unit) : RecyclerView.Adapter<RecipeAdapter.Holder>() {
    var items: List<RecipeSummary> = emptyList()
        set(value) { field = value; notifyDataSetChanged() }

    class Holder(val card: MaterialCardView, val image: ImageView, val title: TextView, val subtitle: TextView) : RecyclerView.ViewHolder(card)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val context = parent.context
        val card = MaterialCardView(context).apply {
            radius = context.dp(14).toFloat()
            cardElevation = context.dp(2).toFloat()
            val p = context.dp(6)
            setContentPadding(p, p, p, p)
            layoutParams = RecyclerView.LayoutParams(-1, context.dp(112)).apply {
                setMargins(context.dp(12), context.dp(6), context.dp(12), context.dp(6))
            }
        }
        val row = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL; gravity = android.view.Gravity.CENTER_VERTICAL }
        val image = ImageView(context).apply { scaleType = ImageView.ScaleType.CENTER_CROP }
        row.addView(image, LinearLayout.LayoutParams(context.dp(100), -1))
        val textBox = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL; setPadding(context.dp(12)) }
        val title = TextView(context).apply { textSize = 17f; maxLines = 2; ellipsize = android.text.TextUtils.TruncateAt.END }
        val subtitle = TextView(context).apply { textSize = 14f }
        textBox.addView(title)
        textBox.addView(subtitle)
        row.addView(textBox, LinearLayout.LayoutParams(0, -2, 1f))
        card.addView(row)
        return Holder(card, image, title, subtitle)
    }
    override fun getItemCount() = items.size
    override fun onBindViewHolder(holder: Holder, position: Int) {
        val item = items[position]
        holder.title.text = item.title
        holder.subtitle.text = item.readyInMinutes?.let { "$it мин" } ?: "Открыть рецепт"
        holder.image.load(item.image)
        holder.card.setOnClickListener { onClick(item) }
    }
}

fun Context.recipeList(adapter: RecipeAdapter): RecyclerView = RecyclerView(this).apply {
    val widthDp = resources.configuration.screenWidthDp
    layoutManager = if (widthDp >= 600) GridLayoutManager(context, 2) else LinearLayoutManager(context)
    this.adapter = adapter
}

class MacroChart(context: Context) : View(context) {
    var values: List<Float> = listOf(0f, 0f, 0f)
        set(value) { field = value; invalidate() }
    private val colors = listOf(0xFF28745A.toInt(), 0xFFE6A23C.toInt(), 0xFF6597C8.toInt())
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val sum = values.sum()
        if (sum <= 0f) return
        val size = minOf(width, height).toFloat() * .82f
        val left = (width - size) / 2
        val top = (height - size) / 2
        var start = -90f
        values.forEachIndexed { index, amount ->
            val sweep = amount / sum * 360f
            canvas.drawArc(left, top, left + size, top + size, start, sweep, true,
                paint.apply { color = colors[index] })
            start += sweep
        }
    }
}
