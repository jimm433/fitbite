package app.fitbite.core.domain

import app.fitbite.core.model.Food
import app.fitbite.core.model.FoodSource

/** 搜尋結果的篩選。 */
enum class FoodFilter(val labelZh: String) {
    EAT_OUT("外食"),
    INGREDIENT("食材"),
    MINE("我的"),
    HIGH_PROTEIN("高蛋白"),
    LOW_KCAL("低熱量"),
    ;

    fun matches(food: Food): Boolean = when (this) {
        EAT_OUT -> food.source == FoodSource.COMMON || food.source == FoodSource.BRAND
        INGREDIENT -> food.source == FoodSource.TFDA
        MINE -> food.source == FoodSource.USER
        // 蛋白質提供三成以上熱量。
        HIGH_PROTEIN -> food.kcalPer100g > 0 && (food.proteinG ?: 0.0) * 4 / food.kcalPer100g >= 0.3
        // 有一般份量的看一份 200 大卡以下，其他看每 100 g 100 大卡以下。
        LOW_KCAL -> food.servingG?.let { food.kcalPer100g * it / 100 <= 200 } ?: (food.kcalPer100g <= 100)
    }

    companion object {
        /** 來源類（外食／食材／我新增的）選多個是「或」，營養類是「且」。 */
        private val SOURCES = setOf(EAT_OUT, INGREDIENT, MINE)

        fun apply(foods: List<Food>, filters: Set<FoodFilter>): List<Food> {
            val sources = filters.intersect(SOURCES)
            val others = filters - SOURCES
            return foods.filter { f -> (sources.isEmpty() || sources.any { it.matches(f) }) && others.all { it.matches(f) } }
        }
    }
}
