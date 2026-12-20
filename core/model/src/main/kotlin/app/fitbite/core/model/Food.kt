package app.fitbite.core.model

/** 食物資料，營養素皆為每 100 公克含量；缺值為 null。 */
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
)

enum class FoodSource { TFDA, USER }
