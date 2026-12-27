package app.fitbite.core.domain

import app.fitbite.core.model.Food
import app.fitbite.core.model.MealType
import kotlin.math.roundToInt

/** 外食快選的「品牌點餐」：依品牌、分組列品項，或直接搜尋。 */
object BrandMenu {
    /** 每個品牌有哪些分組，順序照資料檔（人常點的在前）。 */
    fun groups(foods: List<Food>, brand: FoodBrand): List<String> =
        foods.filter { FoodBrand.of(it) == brand }.map { FoodBrand.groupOf(it) }.distinct()

    fun items(foods: List<Food>, brand: FoodBrand, group: String?): List<Food> =
        foods.filter { FoodBrand.of(it) == brand && (group == null || FoodBrand.groupOf(it) == group) }

    /** 和「記一筆」的搜尋同一套規則，只找品牌品項。 */
    fun search(foods: List<Food>, query: String): List<Food> {
        val terms = FoodSearchTerms.expand(query)
        if (terms.isEmpty()) return emptyList()
        val hits = foods.filter { f ->
            terms.all { variants -> variants.any { f.nameZh.contains(it, ignoreCase = true) || f.alias.contains(it, ignoreCase = true) } }
        }
        return FoodRank.sort(hits, query)
    }

    data class Order(val kcal: Int, val macros: DiaryMath.Macros, val count: Int, val partial: DiaryMath.PartialMacros)

    /** [counts] 是食物 id → 幾份。 */
    fun total(foods: List<Food>, counts: Map<String, Int>): Order {
        val picked = foods.mapNotNull { f -> counts[f.id]?.takeIf { it > 0 }?.let { f to Portion.defaultGrams(f) / 100 * it } }
        fun sum(value: (Food) -> Double?) = picked.sumOf { (f, x) -> (value(f) ?: 0.0) * x }
        return Order(
            kcal = sum { it.kcalPer100g }.roundToInt(),
            macros = DiaryMath.Macros(sum { it.proteinG }, sum { it.carbG }, sum { it.fatG }),
            count = picked.sumOf { (f, _) -> counts.getValue(f.id) },
            partial = DiaryMath.partialMacros(picked.map { (f, x) -> DiaryMath.entryFor(f, x * 100, MealType.SNACK, 0, 0) }),
        )
    }
}
