package com.example.myappagent.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.myappagent.MainActivity
import com.example.myappagent.DetailActivity
import com.example.myappagent.R

class RecipeWidgetProvider : AppWidgetProvider() {
    override fun onEnabled(context: Context) {
        RecipeWidgetWorker.schedule(context)
    }
    override fun onDisabled(context: Context) {
        RecipeWidgetWorker.cancel(context)
    }
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        if (ids.isNotEmpty()) RecipeWidgetWorker.schedule(context)
        ids.forEach { id ->
            val prefs = context.getSharedPreferences("recipe_widget", Context.MODE_PRIVATE)
            val recipeId = prefs.getInt("id", -1)
            val views = RemoteViews(context.packageName, R.layout.recipe_widget)
            views.setTextViewText(R.id.widget_title, prefs.getString("title", "Рецепт дня"))
            views.setTextViewText(R.id.widget_minutes, prefs.getInt("minutes", 0).let { if (it > 0) "$it мин" else if (recipeId < 0) "Обновите виджет" else "Время не указано" })
            val bitmap = RecipeWidgetWorker.cachedImage(context)
            if (bitmap != null) views.setImageViewBitmap(R.id.widget_image, bitmap)
            val open = if (recipeId < 0) Intent(context, MainActivity::class.java)
                else Intent(context, DetailActivity::class.java).putExtra("recipe_id", recipeId)
            views.setOnClickPendingIntent(R.id.widget_root, PendingIntent.getActivity(context, 1, open,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
            val refresh = Intent(context, RecipeWidgetProvider::class.java).setAction(ACTION_REFRESH)
            views.setOnClickPendingIntent(R.id.widget_refresh, PendingIntent.getBroadcast(context, 2, refresh,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
            manager.updateAppWidget(id, views)
        }
        if (ids.isNotEmpty() && context.getSharedPreferences("recipe_widget", Context.MODE_PRIVATE).getInt("id", -1) < 0)
            RecipeWidgetWorker.refresh(context)
    }
    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH) RecipeWidgetWorker.refresh(context)
    }
    companion object { const val ACTION_REFRESH = "com.example.myappagent.REFRESH_WIDGET" }
}
