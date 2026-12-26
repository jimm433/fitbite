package app.fitbite.core.domain

import app.fitbite.core.model.Food
import app.fitbite.core.model.FoodSource
import org.junit.Assert.assertEquals
import org.junit.Test

class FoodRankTest {
    private fun food(name: String, source: FoodSource, alias: String = "") = Food(
        id = name, nameZh = name, alias = alias, nameEn = "", category = "", kcalPer100g = 100.0, proteinG = null,
        fatG = null, carbG = null, sugarG = null, fiberG = null, sodiumMg = null, source = source,
    )

    private fun names(query: String, foods: List<Food>, eaten: List<String> = emptyList()) =
        FoodRank.sort(foods, query, eaten).map { it.nameZh }

    @Test fun milkIsNotAFruit() {
        val foods = listOf(food("牛奶果", FoodSource.TFDA), food("木瓜牛奶", FoodSource.COMMON), food("鮮奶", FoodSource.COMMON))
        assertEquals(listOf("鮮奶", "木瓜牛奶", "牛奶果"), names("牛奶", foods))
    }

    @Test fun averageRowCountsAsTheFoodItself() {
        val foods = listOf(food("雞蛋糕", FoodSource.COMMON), food("雞蛋麵", FoodSource.TFDA), food("雞蛋平均值", FoodSource.TFDA))
        assertEquals("雞蛋平均值", names("雞蛋", foods).first())
    }

    @Test fun eatenFoodsComeFirstButNotBeforeExactName() {
        val foods = listOf(food("拿鐵", FoodSource.COMMON), food("抹茶拿鐵", FoodSource.COMMON), food("燕麥奶拿鐵", FoodSource.COMMON))
        assertEquals(listOf("拿鐵", "燕麥奶拿鐵", "抹茶拿鐵"), names("拿鐵", foods, listOf("燕麥奶拿鐵")))
    }

    @Test fun dailyFoodsBeforeIngredients() {
        val foods = listOf(food("咖啡凍", FoodSource.TFDA), food("美式咖啡", FoodSource.COMMON))
        assertEquals(listOf("美式咖啡", "咖啡凍"), names("咖啡", foods))
    }

    @Test fun nicknameOfDailyFoodIsExact() {
        val foods = listOf(food("咖哩飯", FoodSource.COMMON), food("滷肉飯（小碗）", FoodSource.COMMON, "魯肉飯"))
        assertEquals("滷肉飯（小碗）", names("魯肉飯", foods).first())
    }
}
