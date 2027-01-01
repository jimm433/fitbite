package app.fitbite.core.domain

import app.fitbite.core.model.DietPrefs
import app.fitbite.core.model.Food
import app.fitbite.core.model.MealType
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
        /** 只有便利商店時的搭配。 */
        val storeCombos: List<StoreCombo> = emptyList(),
        /** 這是哪一餐；正餐都吃過或已經很晚時是 null，只推點心。 */
        val meal: MealType? = null,
        /** 今天已經吃得差不多了，但這餐還是該吃，清淡一點就好。 */
        val gentle: Boolean = false,
    )

    data class EatOut(val food: Food, val kcal: Int, val proteinG: Int, val unit: String)

    /** 便利商店一餐：主食加上配的東西。 */
    data class StoreCombo(val items: List<EatOut>) {
        val kcal: Int get() = items.sumOf { it.kcal }
        val proteinG: Int get() = items.sumOf { it.proteinG }
        val label: String get() = items.joinToString("＋") { it.food.nameZh }
    }

    /**
     * 每天輪流推薦：把食物分成 [ROTATION] 組，今天輪到的那組排前面，
     * 選擇夠多時同一樣東西至少隔 3 天才會再出現。[shift] 是使用者按「換一批」的次數。
     */
    data class Rotation(val epochDay: Long, val shift: Int = 0) {
        internal fun rank(id: String): Int =
            Math.floorMod(id.hashCode().toLong() - epochDay - shift, ROTATION.toLong()).toInt()
    }

    private const val ROTATION = 4

    private val STORE_SIDE_CATEGORIES = setOf("超商", "水果", "飲料")
    private val STORE_DRINKS_AND_FRUIT = setOf("無糖豆漿", "鮮奶", "低脂鮮奶", "美式咖啡", "拿鐵", "香蕉", "蘋果", "芭樂", "小番茄")

    private fun eatOutOf(f: Food): EatOut {
        val g = f.servingG!!
        return EatOut(f, (f.kcalPer100g * g / 100).roundToInt(), ((f.proteinG ?: 0.0) * g / 100).roundToInt(), f.servingUnit.orEmpty())
    }

    /** 清單已依好壞排好，把前 [keep] 個依輪替重排：好選擇仍然優先，但每天換花樣。 */
    private fun <T> List<T>.rotated(rotation: Rotation?, keep: Int, id: (T) -> String): List<T> {
        if (rotation == null) return this
        return take(keep).sortedBy { rotation.rank(id(it)) } + drop(keep)
    }

    /** 便利商店組合：一樣主食配一樣小東西，合計落在這餐預算 6～10 成，蛋白質多的優先。 */
    fun storeCombos(commons: List<Food>, budgetKcal: Int, light: Boolean, rotation: Rotation? = null, limit: Int = 2): List<StoreCombo> {
        if (light) return emptyList()
        val items = commons
            .filter { it.servingG != null && it.category in STORE_SIDE_CATEGORIES }
            .filter { it.category == "超商" || it.nameZh in STORE_DRINKS_AND_FRUIT }
            .map(::eatOutOf)
        val mains = items.filter { it.food.category == "超商" && it.kcal >= 180 }
        val sides = items.filter { it.kcal in 1..170 }
        val range = (budgetKcal * 0.6).roundToInt()..budgetKcal
        val best = mains.mapNotNull { m ->
            sides.filter { it.food.id != m.food.id && m.kcal + it.kcal in range }
                .sortedByDescending { it.proteinG }
                .rotated(rotation, 4) { it.food.id }
                .firstOrNull()
                ?.let { StoreCombo(listOf(m, it)) }
        }.sortedByDescending { it.proteinG.toDouble() / it.kcal }
        return best.rotated(rotation, 10) { it.items.first().food.id }
            .distinctBy { it.items.last().food.id }
            .take(limit)
    }

    private val BREAKFAST_CATEGORIES = setOf("早餐", "麵包", "超商")
    private val MEAL_CATEGORIES = setOf("飯類", "麵類", "便當", "小吃", "日式", "韓式", "異國", "速食", "粥", "點心")

    /**
     * 外食推薦：從有一般份量的常見外食裡，挑 1 份熱量落在這餐預算 6～10 成的主餐，
     * 蛋白質不夠時蛋白質多的優先。只剩輕食時不推外食。
     */
    fun eatOut(commons: List<Food>, budgetKcal: Int, proteinGapG: Int, breakfast: Boolean, light: Boolean, limit: Int = 3, rotation: Rotation? = null): List<EatOut> {
        if (light) return emptyList()
        val categories = if (breakfast) BREAKFAST_CATEGORIES else MEAL_CATEGORIES
        return commons
            .filter { it.servingG != null && it.category in categories }
            .map(::eatOutOf)
            .filter { it.kcal in (budgetKcal * 0.6).roundToInt()..budgetKcal }
            .sortedWith(
                if (proteinGapG > 10) compareByDescending<EatOut> { it.proteinG.toDouble() / it.kcal.coerceAtLeast(1) }
                else compareByDescending { it.kcal },
            )
            .rotated(rotation, 24) { it.food.id }
            .distinctBy { it.food.category }
            .take(limit)
    }

    /** 每一餐到幾點以前還算來得及吃；晚餐抓晚一點，加班到八九點也該好好吃一頓。 */
    private val MEAL_UNTIL = listOf(MealType.BREAKFAST to 10, MealType.LUNCH to 14, MealType.DINNER to 22)

    /** 正餐的份量下限：就算今天已經吃很多，也不建議用幾口打發一餐。 */
    private const val MIN_MEAL_KCAL = 350

    /**
     * 今天還沒吃的正餐，最近的在前。看時間，也看 [logged] 記過哪幾餐：
     * 記過的不再算；記了午餐就表示早餐已經跳過。
     */
    fun mealsAhead(hour: Int, logged: Set<MealType> = emptySet()): List<MealType> {
        val lastLogged = MEAL_UNTIL.indexOfLast { it.first in logged }
        return MEAL_UNTIL.filterIndexed { i, (_, until) -> i > lastLogged && hour < until }.map { it.first }
    }

    /** 避開和飲食偏好衝突的，再盡量避開最近吃過的（全部都吃過時才放寬）。 */
    private fun usable(foods: List<Food>, prefs: DietPrefs, recentIds: Set<String>): List<Food> {
        val allowed = foods.filter { DietCheck.allowed(it, prefs) }
        return allowed.filter { it.id !in recentIds }.ifEmpty { allowed }
    }

    /**
     * [prefs] 是過敏原與飲食型態，衝突的一律不推薦；[recentIds] 是最近 3 天吃過的食物，盡量不重複。
     */
    fun plan(
        candidates: List<Food>,
        remainingKcal: Int,
        proteinGapG: Int,
        hour: Int,
        commons: List<Food> = emptyList(),
        prefs: DietPrefs = DietPrefs(),
        recentIds: Set<String> = emptySet(),
        rotation: Rotation? = null,
        logged: Set<MealType> = emptySet(),
        /** 斷食的人今天還能吃的正餐（Fasting.mealsAhead）；沒有斷食時照 [hour] 判斷。 */
        fastingMeals: List<MealType>? = null,
        /** 一天只吃兩餐時，一餐可以多一點，才不會吃不夠。 */
        twoMeals: Boolean = false,
    ): Plan {
        val usableCommons = usable(commons, prefs, recentIds)
        val ahead = fastingMeals ?: mealsAhead(hour, logged)
        val light = ahead.isEmpty()
        val share = if (light) remainingKcal else remainingKcal / ahead.size
        val budget = if (light) share.coerceIn(100, 200) else share.coerceIn(MIN_MEAL_KCAL, if (twoMeals) 900 else 700)
        // 每一項最多佔這餐 45%，才能搭配主食或蔬菜。
        val perItem = budget * 0.45
        val scored = usable(candidates, prefs, recentIds)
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
            suggestions = ordered.rotated(rotation, 8) { it.food.id }.distinctBy { it.food.category }.take(3),
            light = light,
            eatOut = eatOut(usableCommons, budget, proteinGapG, ahead.firstOrNull() == MealType.BREAKFAST, light, rotation = rotation),
            storeCombos = storeCombos(usableCommons, budget, light, rotation),
            meal = ahead.firstOrNull(),
            gentle = !light && share < MIN_MEAL_KCAL,
        )
    }
}
