package com.example.myappagent
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.room.Room
import com.example.myappagent.model.*
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.flow.first
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
@RunWith(AndroidJUnit4::class)
class StorageIntegrationTest {
    private lateinit var db: AppDatabase
    @Before fun setup() { db = Room.inMemoryDatabaseBuilder(InstrumentationRegistry.getInstrumentation().targetContext, AppDatabase::class.java).build() }
    @After fun close() { db.close() }
    @Test fun recipeJsonRoundTrip() = runBlocking {
        val recipe = RecipeDetail(42,"Soup", extendedIngredients=listOf(Ingredient(name="rice",amount=2.0)))
        val adapter = RecipeNetwork.moshi.adapter(RecipeDetail::class.java)
        db.dao().save(FavoriteRecipe(42,"Soup",null,null,adapter.toJson(recipe)))
        assertEquals(recipe, adapter.fromJson(db.dao().favorite(42)!!.detailJson))
    }
    @Test fun removalUpdatesFlow() = runBlocking {
        db.dao().save(FavoriteRecipe(7,"Rice",null,null,"{}"))
        assertEquals(1, db.dao().favorites().first().size)
        db.dao().deleteFavorite(7)
        assertTrue(db.dao().favorites().first().isEmpty())
    }
    @Test fun shoppingRulesPersistCheckedState() = runBlocking {
        val item = ShoppingRules.merge(null, Ingredient(name=" RICE ",amount=2.0,unit="G"))!!
        db.dao().saveItem(item)
        db.dao().saveItem(item.copy(checked=true))
        assertTrue(db.dao().shopping().first().single().checked)
        assertEquals("rice", db.dao().shopping().first().single().name)
    }
}
