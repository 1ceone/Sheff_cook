package com.example.myappagent
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.*
import org.junit.Test
class NavigationUiTest {
    @Test fun opensFavorites() {
        ActivityScenario.launch(MainActivity::class.java).use {
            onView(withText("Избранное")).perform(click())
            onView(isAssignableFrom(androidx.recyclerview.widget.RecyclerView::class.java)).check(matches(isDisplayed()))
            onView(withText("Избранное")).check(matches(isDisplayed()))
        }
    }
    @Test fun ingredientDialogCanBeCancelled() {
        ActivityScenario.launch(MainActivity::class.java).use {
            onView(withContentDescription("Поиск по ингредиентам")).perform(click())
            onView(withText("Продукты через запятую")).check(matches(isDisplayed()))
            onView(withText("Отмена")).perform(click())
            onView(withContentDescription("Поиск по ингредиентам")).check(matches(isDisplayed()))
        }
    }
}
