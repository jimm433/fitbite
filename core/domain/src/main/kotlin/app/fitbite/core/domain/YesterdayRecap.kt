package app.fitbite.core.domain

import app.fitbite.core.model.MealType

/** 早上首頁的一句「昨天回顧」：只說記了幾餐、喝水有沒有達標，不提熱量。 */
object YesterdayRecap {
    val MORNING_HOURS = 5..10

    fun line(mealTypes: Collection<MealType>, waterDone: Boolean, hour: Int): String? {
        if (hour !in MORNING_HOURS) return null
        val meals = MealStampsCount.mainMeals(mealTypes)
        val parts = mutableListOf<String>()
        when {
            meals == 3 -> parts += "昨天三餐都有記錄"
            meals > 0 -> parts += "昨天記錄了 $meals 餐"
        }
        if (waterDone) parts += "喝水也達標了 💧"
        if (parts.isEmpty()) return "昨天休息了一天，今天從早餐開始就好"
        return parts.joinToString("，") + "，今天也一起加油！"
    }

    private object MealStampsCount {
        fun mainMeals(types: Collection<MealType>): Int =
            setOf(MealType.BREAKFAST, MealType.LUNCH, MealType.DINNER).count { it in types }
    }
}
