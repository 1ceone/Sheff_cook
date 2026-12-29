package com.example.myappagent.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.work.*
import com.example.myappagent.BuildConfig
import com.example.myappagent.model.RecipeNetwork
import java.io.File
import java.net.URL
import java.util.concurrent.TimeUnit

class RecipeWidgetWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val provider = ComponentName(applicationContext, RecipeWidgetProvider::class.java)
        if (AppWidgetManager.getInstance(applicationContext).getAppWidgetIds(provider).isEmpty()) {
            return Result.success()
        }
        if (BuildConfig.SPOONACULAR_API_KEY.isBlank()) return Result.failure()
        return try {
            val recipe = RecipeNetwork.api.random().recipes.firstOrNull() ?: return Result.failure()
            val prefs = applicationContext.getSharedPreferences("recipe_widget", Context.MODE_PRIVATE)
            prefs.edit().putInt("id", recipe.id).putString("title", recipe.title)
                .putInt("minutes", recipe.readyInMinutes ?: 0).apply()
            recipe.image?.let { address ->
                URL(address).openStream().use { input ->
                    val original = BitmapFactory.decodeStream(input)
                    if (original != null) {
                        val thumb = Bitmap.createScaledBitmap(original, 176, 176, true)
                        File(applicationContext.cacheDir, "widget_recipe.jpg").outputStream().use {
                            thumb.compress(Bitmap.CompressFormat.JPEG, 75, it)
                        }
                        if (thumb !== original) original.recycle()
                        thumb.recycle()
                    }
                }
            }
            applicationContext.sendBroadcast(Intent(applicationContext, RecipeWidgetProvider::class.java)
                .setAction(AppWidgetManager.ACTION_APPWIDGET_UPDATE).putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS,
                    AppWidgetManager.getInstance(applicationContext).getAppWidgetIds(ComponentName(applicationContext, RecipeWidgetProvider::class.java))))
            Result.success()
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: retrofit2.HttpException) {
            if (e.code() == 429 || e.code() >= 500) retryTransient() else Result.failure()
        } catch (_: java.io.IOException) {
            retryTransient()
        } catch (_: Exception) {
            Result.failure()
        }
    }

    private fun retryTransient(): Result {
        return if (runAttemptCount < 2) Result.retry() else Result.failure()
    }
    companion object {
        fun cancel(context: Context) {
            val manager = WorkManager.getInstance(context)
            manager.cancelUniqueWork("daily_recipe")
            manager.cancelUniqueWork("refresh_recipe")
        }

        private val online = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

        fun schedule(context: Context) {
            WorkManager.getInstance(context).enqueueUniquePeriodicWork("daily_recipe", ExistingPeriodicWorkPolicy.UPDATE,
                PeriodicWorkRequestBuilder<RecipeWidgetWorker>(1, TimeUnit.DAYS)
                    .setConstraints(online)
                    .setInitialDelay(1, TimeUnit.DAYS).build())
        }
        fun refresh(context: Context) {
            WorkManager.getInstance(context).enqueueUniqueWork("refresh_recipe", ExistingWorkPolicy.REPLACE,
                OneTimeWorkRequestBuilder<RecipeWidgetWorker>().setConstraints(online).build())
        }
        fun cachedImage(context: Context): Bitmap? = try {
            File(context.cacheDir, "widget_recipe.jpg").takeIf { it.exists() }?.let { BitmapFactory.decodeFile(it.absolutePath) }
        } catch (_: Exception) { null }
    }
}
