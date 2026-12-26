package app.fitbite.core.model

/** 生理性別，用於基礎代謝率公式。 */
enum class Sex { MALE, FEMALE }

/** 日常活動量，對應 TDEE 活動係數。 */
enum class ActivityLevel(val factor: Double) {
    SEDENTARY(1.2),
    LIGHT(1.375),
    MODERATE(1.55),
    ACTIVE(1.725),
    VERY_ACTIVE(1.9),
}

/** 體重目標類型。 */
enum class GoalType { LOSE, MAINTAIN, GAIN }

/**
 * 使用者基本資料。單位一律公制，並寫在欄位名稱裡。
 */
data class UserProfile(
    val sex: Sex,
    val ageYears: Int,
    val heightCm: Double,
    val weightKg: Double,
    val activityLevel: ActivityLevel,
    val goalType: GoalType,
    val kcalOffset: Int = 0,
)
