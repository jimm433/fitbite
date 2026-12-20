package app.fitbite.core.domain

import app.fitbite.core.model.DiaryEntry
import app.fitbite.core.model.Food
import app.fitbite.core.model.MealType
import kotlin.math.roundToInt

/** 飲食紀錄的計算：份量換算、每日加總、預設餐別。 */
object DiaryMath {

    data class Totals(val kcal: Int, val proteinG: Int, val carbG: Int, val fatG: Int)

    /** 依克數把每 100 g 的營養素換算成一筆紀錄。 */
    fun entryFor(
        food: Food,
        grams: Double,
        mealType: MealType,
        epochDay: Long,
        nowMillis: Long,
    ): DiaryEntry {
        val factor = grams / 100.0
        return DiaryEntry(
            epochDay = epochDay,
            mealType = mealType,
            foodId = food.id,
            name = food.nameZh,
            grams = grams,
            kcal = food.kcalPer100g * factor,
            proteinG = food.proteinG?.times(factor),
            carbG = food.carbG?.times(factor),
            fatG = food.fatG?.times(factor),
            createdAtMillis = nowMillis,
        )
    }

    /** 手動輸入熱量的紀錄。 */
    fun quickEntry(name: String, kcal: Double, mealType: MealType, epochDay: Long, nowMillis: Long) = DiaryEntry(
        epochDay = epochDay,
        mealType = mealType,
        foodId = null,
        name = name.ifBlank { "自訂熱量" },
        grams = null,
        kcal = kcal,
        proteinG = null,
        carbG = null,
        fatG = null,
        createdAtMillis = nowMillis,
    )

    /** 改份量：營養素依新舊克數等比例換算；沒有克數的手動紀錄則直接換成新熱量。 */
    fun rescale(entry: DiaryEntry, newGrams: Double?, newKcal: Double?, mealType: MealType): DiaryEntry {
        val old = entry.grams
        if (old != null && old > 0 && newGrams != null) {
            val f = newGrams / old
            return entry.copy(
                mealType = mealType,
                grams = newGrams,
                kcal = entry.kcal * f,
                proteinG = entry.proteinG?.times(f),
                carbG = entry.carbG?.times(f),
                fatG = entry.fatG?.times(f),
            )
        }
        return entry.copy(mealType = mealType, kcal = newKcal ?: entry.kcal)
    }

    /** 加總；營養素缺值當 0。 */
    fun totals(entries: List<DiaryEntry>) = Totals(
        kcal = entries.sumOf { it.kcal }.roundToInt(),
        proteinG = entries.sumOf { it.proteinG ?: 0.0 }.roundToInt(),
        carbG = entries.sumOf { it.carbG ?: 0.0 }.roundToInt(),
        fatG = entries.sumOf { it.fatG ?: 0.0 }.roundToInt(),
    )

    /** 依目前時間猜最可能的餐別。 */
    fun defaultMealType(hour: Int): MealType = when (hour) {
        in 5..9 -> MealType.BREAKFAST
        in 10..13 -> MealType.LUNCH
        in 17..20 -> MealType.DINNER
        else -> MealType.SNACK
    }
}
