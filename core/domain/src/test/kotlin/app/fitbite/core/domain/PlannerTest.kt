package app.fitbite.core.domain

import app.fitbite.core.model.DiaryEntry
import app.fitbite.core.model.DietPrefs
import app.fitbite.core.model.DietType
import app.fitbite.core.model.FoodTag
import app.fitbite.core.model.MealType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class PlannerTest {
    private val monday = 20_458L // 2026-01-05

    private fun cook(prefs: DietPrefs = DietPrefs(), seed: Int = 0) =
        WeekPlanner.plan(monday, 1600, WeekPlanner.Style.COOK, emptyList(), prefs, seed)

    @Test fun recipesAreConsistent() {
        assertEquals(Recipes.all.size, Recipes.all.map { it.name }.distinct().size)
        Recipes.all.forEach { r ->
            val fromMacros = r.proteinG * 4 + r.carbG * 4 + r.fatG * 9
            assertTrue("${r.name} ${r.kcal} vs $fromMacros", abs(r.kcal - fromMacros) <= 40)
            assertTrue(r.ingredients.size >= 3)
        }
    }

    @Test fun weekHasThreeMealsADayWithoutCloseRepeats() {
        val plan = cook()
        assertEquals(21, plan.size)
        plan.filter { it.meal != MealType.BREAKFAST }.groupBy { it.name }.values.forEach { same ->
            same.map { it.epochDay }.sorted().zipWithNext().forEach { (a, b) -> assertTrue("${same.first().name} $a $b", b - a > 3) }
        }
    }

    @Test fun planRespectsDiet() {
        val veg = cook(DietPrefs(type = DietType.VEGAN))
        val banned = DietType.VEGAN.excludes
        assertTrue(veg.isNotEmpty())
        veg.forEach { s -> assertTrue(s.name, Recipes.byName(s.name)!!.tags.none { it in banned }) }
        val noEgg = cook(DietPrefs(avoid = setOf(FoodTag.EGG), dislikes = listOf("絲瓜")))
        noEgg.forEach { s -> assertTrue(FoodTag.EGG !in Recipes.byName(s.name)!!.tags && "絲瓜" !in s.name) }
    }

    @Test fun seedAndSwapChangeThings() {
        val plan = cook()
        assertNotEquals(plan.map { it.name }, cook(seed = 1).map { it.name })
        val lunch = plan.first { it.meal == MealType.LUNCH }
        val options = WeekPlanner.options(lunch.epochDay, lunch.meal, WeekPlanner.Style.COOK, emptyList(), DietPrefs())
        val other = WeekPlanner.swap(lunch, plan, options, 1600, 3)!!
        assertNotEquals(lunch.name, other.name)
    }

    @Test fun mixedCooksOnlyOnWeekends() {
        val plan = WeekPlanner.plan(monday, 1600, WeekPlanner.Style.MIXED, emptyList(), DietPrefs())
        assertEquals(setOf(monday + 5, monday + 6), plan.map { it.epochDay }.toSet())
    }

    @Test fun remembersStyleOfExistingPlan() {
        val plan = cook()
        assertEquals(WeekPlanner.Style.COOK, WeekPlanner.styleOf(plan))
        assertEquals(WeekPlanner.Style.MIXED, WeekPlanner.styleOf(plan.mapIndexed { i, s -> if (i == 0) s.copy(recipe = false) else s }))
        assertEquals(WeekPlanner.Style.EAT_OUT, WeekPlanner.styleOf(emptyList()))
    }

    @Test fun shoppingMergesAndSkipsPantry() {
        val lines = ShoppingList.merge(listOf("雞蛋" to "2 顆", "雞蛋" to "1 顆", "香蕉" to "1 根", "香蕉" to "半根"))
        assertEquals(listOf(ShoppingList.Line("雞蛋", "3 顆"), ShoppingList.Line("香蕉", "1 根＋半根")), lines)
        val need = ShoppingList.forRecipes(listOf(Recipes.byName("番茄炒蛋飯")!!), listOf("雞蛋", "蔥"))
        assertTrue(need.none { it.name == "雞蛋" })
        assertTrue(need.any { it.name == "番茄" })
        assertTrue(ShoppingList.sameItem("鮭魚切片", "鮭魚"))
    }

    @Test fun pantrySuggestions() {
        val found = Recipes.fromPantry(listOf("雞蛋", "番茄", "白飯", "蔥", "油"), DietPrefs())
        assertEquals("番茄炒蛋飯", found.first().first.name)
        assertTrue(found.first().second.isEmpty())
        assertTrue(Recipes.fromPantry(emptyList(), DietPrefs()).isEmpty())
    }

    private fun entry(day: Long, meal: MealType, price: Int?) =
        DiaryEntry(0, day, meal, null, "x", null, 500.0, null, null, null, 0, price = price)

    @Test fun spending() {
        val entries = listOf(
            entry(1, MealType.LUNCH, 100), entry(1, MealType.DINNER, 150), entry(2, MealType.LUNCH, 90), entry(3, MealType.LUNCH, null),
        )
        val s = Spending.of(entries, 1, 7, 200)!!
        assertEquals(340, s.total)
        assertEquals(170, s.averagePerDay)
        assertEquals(1, s.daysOverBudget)
        assertEquals(190, s.byMeal.first { it.first == MealType.LUNCH }.second)
        assertNull(Spending.of(entries, 3, 7, 200))
        assertNull(Spending.ofDay(listOf(entry(3, MealType.LUNCH, null))))
    }
}
