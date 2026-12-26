package app.fitbite.core.model

/**
 * 使用者在引導流程填寫並儲存的資料。
 * 年齡以出生年儲存，計算時才換算成歲數。
 */
data class ProfileSettings(
    val sex: Sex,
    val birthYear: Int,
    val heightCm: Double,
    val weightKg: Double,
    val activityLevel: ActivityLevel,
    val goalType: GoalType,
    /** 未滿 18 歲、懷孕或哺乳中：不提供減重或增重目標，只做紀錄。 */
    val weightGoalRestricted: Boolean,
    /** 依體重變化微調的每日熱量（可正可負），見 TargetAdjust。 */
    val kcalOffset: Int = 0,
) {
    fun toUserProfile(currentYear: Int): UserProfile = UserProfile(
        sex = sex,
        ageYears = (currentYear - birthYear).coerceAtLeast(0),
        heightCm = heightCm,
        weightKg = weightKg,
        activityLevel = activityLevel,
        // 旅行時先維持體重就好，不給減重壓力。
        goalType = if (weightGoalRestricted || DayClock.isTravelling()) GoalType.MAINTAIN else goalType,
        kcalOffset = if (weightGoalRestricted || DayClock.isTravelling()) 0 else kcalOffset,
    )
}
