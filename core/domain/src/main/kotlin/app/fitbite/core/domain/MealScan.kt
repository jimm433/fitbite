package app.fitbite.core.domain

import app.fitbite.core.model.DiaryEntry
import app.fitbite.core.model.MealType

/** AI 照片辨識結果的整理：過濾不合理數字、換成紀錄。 */
object MealScan {

    /** AI 回傳的一項食物（未經檢查）。 */
    data class RawItem(
        val name: String?,
        val grams: Double?,
        val kcal: Double?,
        val proteinG: Double?,
        val carbG: Double?,
        val fatG: Double?,
    )

    data class Item(
        val name: String,
        val grams: Double?,
        val kcal: Double,
        val proteinG: Double?,
        val carbG: Double?,
        val fatG: Double?,
    )

    /** 給 AI 的指示（繁體中文、台灣常見份量）。 */
    const val PROMPT = "這是一張餐點照片。請辨識照片中每一樣食物，用繁體中文（台灣用語）寫名稱，" +
        "估計可食用部分的重量（公克）與熱量（大卡），以及蛋白質、碳水化合物、脂肪（公克）。" +
        "依台灣常見份量估計；看不清楚的就依常見份量估。照片裡沒有食物時回傳空陣列。"

    private fun Double?.sane(max: Double): Double? = this?.takeIf { !it.isNaN() && it >= 0 && it <= max }

    fun clean(raw: List<RawItem>): List<Item> = raw.mapNotNull { r ->
        val name = r.name?.trim()?.take(40)?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
        val kcal = r.kcal.sane(5000.0) ?: return@mapNotNull null
        Item(
            name = name,
            grams = r.grams.sane(3000.0)?.takeIf { it > 0 },
            kcal = kcal,
            proteinG = r.proteinG.sane(500.0),
            carbG = r.carbG.sane(1000.0),
            fatG = r.fatG.sane(500.0),
        )
    }.take(12)

    fun toEntry(item: Item, mealType: MealType, epochDay: Long, nowMillis: Long) = DiaryEntry(
        epochDay = epochDay,
        mealType = mealType,
        foodId = null,
        name = item.name,
        grams = item.grams,
        kcal = item.kcal,
        proteinG = item.proteinG,
        carbG = item.carbG,
        fatG = item.fatG,
        createdAtMillis = nowMillis,
    )
}
