package app.fitbite.core.domain

import app.fitbite.core.model.Food
import kotlin.math.roundToInt

/**
 * 「下一餐建議」：依今天剩下的熱量與蛋白質缺口，從常見食物裡挑高蛋白、份量合理的選項。
 * 只建議「吃什麼、吃多少」，剩餘熱量很少時不建議空腹，改推輕食。
 */
object NextMeal {

    /**
     * 首頁推薦用的常見原型食物（食藥署資料庫 id）：雞胸、雞蛋、傳統豆腐、豆漿、豬小里肌、牛腱、
     * 毛豆仁、原味優格、低脂鮮乳、紅肉地瓜、燕麥、香蕉、蘋果、芭樂、花椰菜。
     */
    val candidateIds = listOf(
        "I0402402", "K0100101", "R4700901", "R5000101", "I0306101", "I0108301", "H1100101", "L0322101",
        "L0106101", "B0400401", "A0800101", "D08001", "D32004", "D15002", "E5800101",
    )

    /** 資料庫名稱較學術，首頁顯示用口語名稱。 */
    private val friendlyNames = mapOf(
        "I0402402" to "雞胸肉", "K0100101" to "雞蛋", "R4700901" to "傳統豆腐", "R5000101" to "豆漿",
        "I0306101" to "豬小里肌", "I0108301" to "牛腱", "H1100101" to "毛豆仁", "L0322101" to "原味優格",
        "L0106101" to "低脂鮮奶", "B0400401" to "地瓜", "A0800101" to "燕麥", "D08001" to "香蕉",
        "D32004" to "蘋果", "D15002" to "芭樂", "E5800101" to "花椰菜",
    )

    data class Suggestion(val food: Food, val grams: Int, val kcal: Int, val proteinG: Int) {
        val label: String get() = friendlyNames[food.id] ?: food.nameZh
    }

    data class Plan(
        val mealBudgetKcal: Int,
        val proteinGapG: Int,
        val suggestions: List<Suggestion>,
        val light: Boolean,
        /** 外食的話可以點什麼（1 份就差不多這餐的量）。 */
        val eatOut: List<EatOut> = emptyList(),
    )

    data class EatOut(val food: Food, val kcal: Int, val proteinG: Int, val unit: String)

    private val BREAKFAST_CATEGORIES = setOf("早餐", "麵包", "超商")
    private val MEAL_CATEGORIES = setOf("飯類", "麵類", "便當", "小吃", "日式", "韓式", "粥", "點心")

    /**
     * 外食推薦：從有一般份量的常見外食裡，挑 1 份熱量落在這餐預算 6～10 成的主餐，
     * 蛋白質不夠時蛋白質多的優先。只剩輕食時不推外食。
     */
    fun eatOut(commons: List<Food>, budgetKcal: Int, proteinGapG: Int, hour: Int, light: Boolean, limit: Int = 3): List<EatOut> {
        if (light) return emptyList()
        val categories = if (hour < 10) BREAKFAST_CATEGORIES else MEAL_CATEGORIES
        return commons.asSequence()
            .filter { it.servingG != null && it.category in categories }
            .map { f ->
                val g = f.servingG!!
                EatOut(f, (f.kcalPer100g * g / 100).roundToInt(), ((f.proteinG ?: 0.0) * g / 100).roundToInt(), f.servingUnit.orEmpty())
            }
            .filter { it.kcal in (budgetKcal * 0.6).roundToInt()..budgetKcal }
            .sortedWith(
                if (proteinGapG > 10) compareByDescending<EatOut> { it.proteinG.toDouble() / it.kcal.coerceAtLeast(1) }
                else compareByDescending { it.kcal },
            )
            .distinctBy { it.food.category }
            .take(limit)
            .toList()
    }

    /** 依時間估計今天還剩幾餐（含正在吃的這餐）。 */
    fun mealsLeft(hour: Int): Int = when {
        hour < 10 -> 3
        hour < 14 -> 2
        hour < 20 -> 1
        else -> 0
    }

    fun plan(candidates: List<Food>, remainingKcal: Int, proteinGapG: Int, hour: Int, commons: List<Food> = emptyList()): Plan {
        val left = mealsLeft(hour)
        val light = left == 0 || remainingKcal < 250
        val budget = if (light) remainingKcal.coerceIn(100, 200) else (remainingKcal / left).coerceIn(250, 700)
        // 每一項最多佔這餐 45%，才能搭配主食或蔬菜。
        val perItem = budget * 0.45
        val scored = candidates
            .filter { it.kcalPer100g > 0 && it.proteinG != null }
            .distinctBy { it.id }
            .map { food ->
                val grams = (perItem / food.kcalPer100g * 100).coerceIn(30.0, 250.0)
                val rounded = ((grams / 10).roundToInt() * 10).coerceAtLeast(30)
                val factor = rounded / 100.0
                Suggestion(
                    food = food,
                    grams = rounded,
                    kcal = (food.kcalPer100g * factor).roundToInt(),
                    proteinG = ((food.proteinG ?: 0.0) * factor).roundToInt(),
                )
            }
        val ordered = if (proteinGapG > 10 && !light) {
            scored.sortedByDescending { (it.food.proteinG ?: 0.0) / it.food.kcalPer100g }
        } else {
            // 蛋白質已足夠或只剩輕食：熱量密度低的優先（蔬果、乳品）。
            scored.sortedBy { it.food.kcalPer100g }
        }
        return Plan(
            mealBudgetKcal = budget,
            proteinGapG = proteinGapG.coerceAtLeast(0),
            suggestions = ordered.distinctBy { it.food.category }.take(3),
            light = light,
            eatOut = eatOut(commons, budget, proteinGapG, hour, light),
        )
    }
}
