package app.fitbite.core.domain

import app.fitbite.core.model.MealType
import java.time.LocalDateTime
import java.time.LocalTime

/** 用餐提醒的時段（可自訂），以及下一次該在什麼時候提醒。 */
object ReminderSchedule {

    val defaultTimes: Map<MealType, LocalTime> = mapOf(
        MealType.BREAKFAST to LocalTime.of(8, 30),
        MealType.LUNCH to LocalTime.of(12, 30),
        MealType.DINNER to LocalTime.of(18, 30),
    )

    /** 會提醒的三餐。 */
    val meals: List<MealType> = listOf(MealType.BREAKFAST, MealType.LUNCH, MealType.DINNER)

    /** 嚴格晚於 [now] 的下一個時段；今天都過了就排明天最早的那一個。 */
    fun next(now: LocalDateTime, times: Map<MealType, LocalTime> = defaultTimes): Pair<LocalDateTime, MealType> {
        val slots = meals.map { (times[it] ?: defaultTimes.getValue(it)) to it }.sortedBy { it.first }
        val today = now.toLocalDate()
        slots.forEach { (time, meal) ->
            val at = today.atTime(time)
            if (at.isAfter(now)) return at to meal
        }
        val (time, meal) = slots.first()
        return today.plusDays(1).atTime(time) to meal
    }

    fun message(meal: MealType, mascotName: String): String = when (meal) {
        MealType.BREAKFAST -> "早安！${mascotName}在等你分享早餐吃了什麼。"
        MealType.LUNCH -> "午餐時間到了，吃完記得記一下喔。"
        MealType.DINNER -> "晚餐吃了什麼呢？記下來，${mascotName}幫你算今天的熱量。"
        MealType.SNACK -> "記得記錄點心喔。"
        MealType.LATE_NIGHT -> "宵夜也可以記一下喔。"
    }
}
