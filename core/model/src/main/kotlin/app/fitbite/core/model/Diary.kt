package app.fitbite.core.model

/** 餐別。 */
enum class MealType(val labelZh: String) {
    BREAKFAST("早餐"),
    LUNCH("午餐"),
    DINNER("晚餐"),
    SNACK("點心"),
    LATE_NIGHT("宵夜"),
}

/**
 * 一筆飲食紀錄。營養素已依份量換算好並存下來，之後食物資料更新也不會改到舊紀錄。
 * [epochDay] 為 LocalDate.toEpochDay()，[foodId] 為 null 表示手動輸入的熱量。
 */
data class DiaryEntry(
    val id: Long = 0,
    val epochDay: Long,
    val mealType: MealType,
    val foodId: String?,
    val name: String,
    val grams: Double?,
    val kcal: Double,
    val proteinG: Double?,
    val carbG: Double?,
    val fatG: Double?,
    val createdAtMillis: Long,
    val sugarG: Double? = null,
    val fiberG: Double? = null,
    val sodiumMg: Double? = null,
    /** 花了多少錢（新台幣元），沒記就是 null。 */
    val price: Int? = null,
)
