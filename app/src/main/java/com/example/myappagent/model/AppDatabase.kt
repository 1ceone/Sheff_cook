package com.example.myappagent.model

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "favorites")
data class FavoriteRecipe(
    @PrimaryKey val id: Int,
    val title: String,
    val image: String?,
    val minutes: Int?,
    val detailJson: String
)

@Entity(tableName = "shopping", primaryKeys = ["name", "unit"])
data class ShoppingItem(
    val name: String,
    val unit: String,
    val amount: Double,
    val checked: Boolean = false
)

@Dao
interface RecipeDao {
    @Query("SELECT * FROM favorites ORDER BY title") fun favorites(): Flow<List<FavoriteRecipe>>
    @Query("SELECT * FROM favorites WHERE id = :id LIMIT 1") suspend fun favorite(id: Int): FavoriteRecipe?
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun save(recipe: FavoriteRecipe)
    @Query("DELETE FROM favorites WHERE id = :id") suspend fun deleteFavorite(id: Int)
    @Query("SELECT * FROM shopping ORDER BY checked, name") fun shopping(): Flow<List<ShoppingItem>>
    @Query("SELECT * FROM shopping WHERE name = :name AND unit = :unit LIMIT 1") suspend fun shoppingItem(name: String, unit: String): ShoppingItem?
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun saveItem(item: ShoppingItem)
    @Query("UPDATE shopping SET checked = :checked WHERE name = :name AND unit = :unit")
    suspend fun setChecked(name: String, unit: String, checked: Boolean)
    @Query("DELETE FROM shopping WHERE name = :name AND unit = :unit") suspend fun deleteItem(name: String, unit: String)
}

@Database(entities = [FavoriteRecipe::class, ShoppingItem::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun dao(): RecipeDao
    companion object {
        @Volatile private var instance: AppDatabase? = null
        fun get(context: Context): AppDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, "recipes.db")
                .build().also { instance = it }
        }
    }
}
