package app.fitbite.core.domain

import app.fitbite.core.model.MealType

/** 記錄頁的三餐打卡：只看有沒有記錄，不看吃多少。 */
object MealStamps {
    val MAIN = listOf(MealType.BREAKFAST, MealType.LUNCH, MealType.DINNER)

    fun line(logged: Collection<MealType>, isToday: Boolean): String {
        val missing = MAIN.filterNot { it in logged }
        return when {
            missing.isEmpty() -> "三餐都記錄了，好好吃飯的一天 ✨"
            !isToday -> "這天記錄了 ${MAIN.size - missing.size} 餐"
            missing.size == MAIN.size -> "今天還沒記錄，從下一餐開始就好"
            else -> "還差" + missing.joinToString("、") { it.labelZh } + "，記得好好吃"
        }
    }
}
