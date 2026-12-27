package app.fitbite.core.domain

import app.fitbite.core.model.DiaryEntry
import app.fitbite.core.model.Food
import app.fitbite.core.model.MealType
import app.fitbite.core.model.Nutrients
import app.fitbite.core.model.nutrientsPer100g
import app.fitbite.core.model.with
import kotlin.math.roundToInt

/** 飲食紀錄的計算：份量換算、每日加總、預設餐別。 */
object DiaryMath {

    data class Totals(val kcal: Int, val proteinG: Int, val carbG: Int, val fatG: Int, val partial: PartialMacros = PartialMacros())

    /** 哪幾項是不完整的加總（有食物沒有這項資料），實際會更多。 */
    data class PartialMacros(val protein: Boolean = false, val carb: Boolean = false, val fat: Boolean = false)

    /** 加總的寫法：完整的寫數字，只有一部分有資料的寫「30+」，全都不知道的寫「—」，不寫成 0。 */
    fun amount(grams: Int, partial: Boolean): String = when {
        !partial -> "$grams"
        grams == 0 -> "—"
        else -> "$grams+"
    }

    fun partialMacros(entries: List<DiaryEntry>): PartialMacros {
        fun of(sel: (DiaryEntry) -> Double?) = entries.any { it.kcal > 0 && sel(it) == null }
        return PartialMacros(of { it.proteinG }, of { it.carbG }, of { it.fatG })
    }

    data class Macros(val proteinG: Double, val carbG: Double, val fatG: Double)

    /**
     * 糖、膳食纖維、鈉的加總。不是每種食物都有資料：完全沒資料時為 null，
     * 只有部分有資料時 [partial] 為 true，畫面上要寫「至少」。
     */
    data class Micro(val amount: Int?, val partial: Boolean)

    data class Micros(val sugarG: Micro, val fiberG: Micro, val sodiumMg: Micro)

    fun micros(entries: List<DiaryEntry>): Micros {
        fun of(sel: (DiaryEntry) -> Double?): Micro {
            val known = entries.mapNotNull(sel)
            return Micro(if (known.isEmpty()) null else known.sum().roundToInt(), known.size < entries.size)
        }
        return Micros(sugarG = of { it.sugarG }, fiberG = of { it.fiberG }, sodiumMg = of { it.sodiumMg })
    }

    /** 只輸入熱量、沒取名時的名稱。 */
    const val UNNAMED = "自訂熱量"

    /** 國健署建議：膳食纖維每日 25～35 g、鈉每日不超過 2,400 mg。 */
    const val FIBER_GOAL_G = 25
    const val SODIUM_LIMIT_MG = 2_400

    /** 依克數把每 100 g 的營養素換算成一筆紀錄；資料裡沒有的用自己填的 [filled]（這個份量的量）補上。 */
    fun entryFor(
        food: Food,
        grams: Double,
        mealType: MealType,
        epochDay: Long,
        nowMillis: Long,
        filled: Nutrients = Nutrients(),
    ): DiaryEntry {
        val factor = grams / 100.0
        return DiaryEntry(
            epochDay = epochDay,
            mealType = mealType,
            foodId = food.id,
            name = food.nameZh,
            grams = grams,
            kcal = food.kcalPer100g * factor,
            proteinG = null,
            carbG = null,
            fatG = null,
            createdAtMillis = nowMillis,
        ).with((food.nutrientsPer100g * factor).orElse(filled))
    }

    /** 有熱量、但蛋白質／碳水／脂肪沒有填齊的筆數：這些加總時只能當 0，畫面上要說明實際會更多。 */
    fun missingMacros(entries: List<DiaryEntry>): Int =
        entries.count { it.kcal > 0 && (it.proteinG == null || it.carbG == null || it.fatG == null) }

    /** 手動輸入熱量的紀錄；外食估算另外帶三大營養素，自己填的放 [nutrients]。 */
    fun quickEntry(
        name: String,
        kcal: Double,
        mealType: MealType,
        epochDay: Long,
        nowMillis: Long,
        macros: Macros? = null,
        price: Int? = null,
        nutrients: Nutrients? = null,
    ) = DiaryEntry(
        epochDay = epochDay,
        mealType = mealType,
        foodId = null,
        name = name.ifBlank { UNNAMED },
        grams = null,
        kcal = kcal,
        proteinG = macros?.proteinG,
        carbG = macros?.carbG,
        fatG = macros?.fatG,
        createdAtMillis = nowMillis,
        price = price,
    ).let { if (nutrients == null) it else it.with(nutrients) }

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
                sugarG = entry.sugarG?.times(f),
                fiberG = entry.fiberG?.times(f),
                sodiumMg = entry.sodiumMg?.times(f),
            )
        }
        if (newKcal == null) return entry.copy(mealType = mealType)
        // 沒有克數的外食估算：改熱量時營養素跟著等比例調整。
        val f = if (entry.kcal > 0) newKcal / entry.kcal else 1.0
        return entry.copy(
            mealType = mealType,
            kcal = newKcal,
            proteinG = entry.proteinG?.times(f),
            carbG = entry.carbG?.times(f),
            fatG = entry.fatG?.times(f),
            sugarG = entry.sugarG?.times(f),
            fiberG = entry.fiberG?.times(f),
            sodiumMg = entry.sodiumMg?.times(f),
        )
    }

    /** 加總；沒有資料的營養素加不進去，記在 [Totals.partial]。 */
    fun totals(entries: List<DiaryEntry>) = Totals(
        kcal = entries.sumOf { it.kcal }.roundToInt(),
        proteinG = entries.sumOf { it.proteinG ?: 0.0 }.roundToInt(),
        carbG = entries.sumOf { it.carbG ?: 0.0 }.roundToInt(),
        fatG = entries.sumOf { it.fatG ?: 0.0 }.roundToInt(),
        partial = partialMacros(entries),
    )

    /** 依目前時間猜最可能的餐別。 */
    fun defaultMealType(hour: Int): MealType = when (hour) {
        in 5..9 -> MealType.BREAKFAST
        in 10..13 -> MealType.LUNCH
        in 17..20 -> MealType.DINNER
        in 21..23, in 0..4 -> MealType.LATE_NIGHT
        else -> MealType.SNACK
    }
}
