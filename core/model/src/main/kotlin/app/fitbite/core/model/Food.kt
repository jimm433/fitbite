package app.fitbite.core.model

/**
 * 食物資料，營養素皆為每 100 公克含量；缺值為 null。
 * 外食、小吃這類有「一般份量」的食物另外帶 [servingG]（一份幾公克）與 [servingUnit]（碗、個、杯…）。
 */
data class Food(
    val id: String,
    val nameZh: String,
    val alias: String,
    val nameEn: String,
    val category: String,
    val kcalPer100g: Double,
    val proteinG: Double?,
    val fatG: Double?,
    val carbG: Double?,
    val sugarG: Double?,
    val fiberG: Double?,
    val sodiumMg: Double?,
    val source: FoodSource,
    val servingG: Double? = null,
    val servingUnit: String? = null,
    /** 已標示的成分（外食資料才有）；沒標示的由名稱推測，見 DietCheck。 */
    val tags: Set<FoodTag> = emptySet(),
) {
    /** 店家只公布「一份」的營養、沒有公布重量：只能選幾份，[servingG] 的 100 g 只是換算用。 */
    val byPortion: Boolean get() = isByPortion(id)

    companion object {
        const val BY_PORTION_PREFIX = "BP"

        fun isByPortion(foodId: String?): Boolean = foodId?.startsWith(BY_PORTION_PREFIX) == true
    }
}

/** TFDA：食藥署資料；COMMON：App 內建的常見外食估算值；BRAND：超商、速食店與包裝食品公布的營養；USER：使用者自訂。 */
enum class FoodSource { TFDA, COMMON, BRAND, USER }
