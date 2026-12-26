package app.fitbite.core.domain

import app.fitbite.core.model.DietPrefs
import app.fitbite.core.model.DietType
import app.fitbite.core.model.Food
import app.fitbite.core.model.FoodSource
import app.fitbite.core.model.FoodTag
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DietCheckTest {
    private fun food(name: String, cat: String = "", tags: Set<FoodTag> = emptySet(), source: FoodSource = FoodSource.TFDA) = Food(
        id = name, nameZh = name, alias = "", nameEn = "", category = cat, kcalPer100g = 200.0,
        proteinG = 10.0, fatG = null, carbG = null, sugarG = null, fiberG = null, sodiumMg = null,
        source = source, servingG = 200.0, servingUnit = "份", tags = tags,
    )

    @Test fun namesThatLookLikeMeatAreNotMeat() {
        assertFalse(FoodTag.BEEF in DietCheck.infer("牛奶", "乳品類"))
        assertFalse(FoodTag.BEEF in DietCheck.infer("牛蒡", "蔬菜類"))
        assertFalse(FoodTag.POULTRY in DietCheck.infer("雞蛋", "蛋類"))
        assertFalse(FoodTag.MILK in DietCheck.infer("椰奶", "飲料類"))
        assertTrue(FoodTag.BEEF in DietCheck.infer("牛肉餡餅", ""))
    }

    @Test fun categoryFillsInWhatNamesMiss() {
        assertTrue(FoodTag.FISH in DietCheck.infer("鮸", "魚貝類"))
        assertEquals(setOf(FoodTag.CRUSTACEAN), DietCheck.infer("草蝦仁", "魚貝類"))
        assertTrue(DietCheck.infer("板腱", "肉類").containsAll(setOf(FoodTag.BEEF, FoodTag.PORK)))
    }

    @Test fun vegetarianFoodIsNotMeat() {
        val veg = DietPrefs(type = DietType.OVO_LACTO)
        assertTrue(DietCheck.allowed(food("冷凍素食水餃"), veg))
        assertTrue(DietCheck.allowed(food("雞蛋", "蛋類"), veg))
        assertFalse(DietCheck.allowed(food("雞蛋", "蛋類"), DietPrefs(type = DietType.VEGAN)))
        assertFalse(DietCheck.allowed(food("鮭魚切片", "魚貝類"), veg))
        assertTrue(DietCheck.allowed(food("鮭魚切片", "魚貝類"), DietPrefs(type = DietType.PESCO)))
    }

    @Test fun warningListsReasons() {
        val f = food("宮保雞丁", tags = setOf(FoodTag.PEANUT, FoodTag.POULTRY), source = FoodSource.COMMON)
        val prefs = DietPrefs(avoid = setOf(FoodTag.PEANUT), dislikes = listOf("雞丁"))
        assertEquals("可能含有：花生、不喜歡的「雞丁」", DietCheck.warning(f, prefs))
        assertNull(DietCheck.warning(f, DietPrefs()))
    }

    @Test fun dislikesAreSplit() {
        assertEquals(listOf("香菜", "苦瓜", "茄子"), DietCheck.parseDislikes(" 香菜、苦瓜 茄子,香菜"))
    }

    @Test fun tagsRoundTrip() {
        val tags = setOf(FoodTag.MILK, FoodTag.CRUSTACEAN)
        assertEquals(tags, FoodTag.parse(FoodTag.format(tags)))
        assertTrue(FoodTag.parse(null).isEmpty())
    }

    @Test fun recommendationsNeverIncludeAllergens() {
        val commons = listOf(
            food("花生麵", "麵類", setOf(FoodTag.PEANUT), FoodSource.COMMON),
            food("清湯麵", "麵類", emptySet(), FoodSource.COMMON),
        )
        val prefs = DietPrefs(avoid = setOf(FoodTag.PEANUT))
        // 清湯麵最近吃過也只能再推薦它，不會為了不重複而推有過敏原的。
        val plan = NextMeal.plan(emptyList(), 1000, 0, 12, commons, prefs, recentIds = setOf("清湯麵"))
        assertEquals(listOf("清湯麵"), plan.eatOut.map { it.food.nameZh })
    }

    @Test fun rotationAvoidsRepeatsForThreeDays() {
        val commons = (1..40).map { food("飯$it", "飯類", emptySet(), FoodSource.COMMON) }
        val picks = (0L..3L).map { day ->
            NextMeal.plan(emptyList(), 1000, 0, 12, commons, rotation = NextMeal.Rotation(day)).eatOut.single().food.id
        }
        assertEquals(4, picks.distinct().size)
    }

    @Test fun storeComboFitsBudget() {
        val main = food("雞肉沙拉", "超商", source = FoodSource.COMMON)
        val side = food("無糖豆漿", "飲料", source = FoodSource.COMMON).copy(kcalPer100g = 50.0)
        val combo = NextMeal.storeCombos(listOf(main, side), 600, light = false).single()
        assertEquals("雞肉沙拉＋無糖豆漿", combo.label)
        assertEquals(500, combo.kcal)
        assertTrue(NextMeal.storeCombos(listOf(main, side), 600, light = true).isEmpty())
    }
}
