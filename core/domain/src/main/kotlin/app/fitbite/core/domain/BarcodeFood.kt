package app.fitbite.core.domain

import app.fitbite.core.model.Food
import app.fitbite.core.model.FoodSource

/** 掃條碼查到的包裝食品，轉成 App 的食物資料（每 100 g）。 */
object BarcodeFood {
    const val CATEGORY = "包裝食品"

    /** 商品條碼（EAN-8、UPC-A、EAN-13）才去查。 */
    fun isProductCode(code: String): Boolean = code.length in setOf(8, 12, 13) && code.all { it.isDigit() }

    /** 掃到的條碼存成食物時用的 id，同一個條碼只會存一筆。 */
    fun idFor(code: String): String = "B$code"

    /**
     * 營養標示（每 100 g）→ 食物。沒有熱量就回 null。
     * 只有千焦（kJ）時換算成大卡；鈉只給公克時換成毫克；一份幾公克有就記下來。
     */
    fun toFood(
        code: String,
        name: String?,
        brand: String?,
        kcal100: Double?,
        kj100: Double?,
        protein100: Double?,
        fat100: Double?,
        carb100: Double?,
        sugar100: Double?,
        fiber100: Double?,
        sodium100g: Double?,
        servingG: Double?,
    ): Food? {
        val kcal = kcal100?.takeIf { it >= 0 } ?: kj100?.takeIf { it >= 0 }?.let { it / 4.184 } ?: return null
        if (kcal > 900) return null
        val cleanName = name?.trim().orEmpty().ifBlank { "包裝食品 $code" }
        return Food(
            id = idFor(code),
            nameZh = cleanName,
            alias = brand?.trim().orEmpty(),
            nameEn = "",
            category = CATEGORY,
            kcalPer100g = kcal,
            proteinG = protein100,
            fatG = fat100,
            carbG = carb100,
            sugarG = sugar100,
            fiberG = fiber100,
            sodiumMg = sodium100g?.let { it * 1000 },
            source = FoodSource.USER,
            servingG = servingG?.takeIf { it > 0 && it <= 2000 },
            servingUnit = servingG?.takeIf { it > 0 && it <= 2000 }?.let { "份" },
        )
    }

    /** 從「30 g」「1 包 (45g)」這類文字抓出一份的公克數，抓不到回 null。 */
    fun parseServingGrams(text: String?): Double? {
        if (text.isNullOrBlank()) return null
        val m = Regex("""(\d+(?:\.\d+)?)\s*(g|公克|克|ml|毫升)""", RegexOption.IGNORE_CASE).find(text) ?: return null
        return m.groupValues[1].toDoubleOrNull()
    }
}
