package app.fitbite.core.model

/** 每日熱量與三大營養素目標。 */
data class NutritionTarget(
    val kcal: Int,
    val proteinG: Int,
    val carbG: Int,
    val fatG: Int,
)
