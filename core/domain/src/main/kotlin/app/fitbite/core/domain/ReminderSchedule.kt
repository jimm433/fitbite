package app.fitbite.core.domain

import app.fitbite.core.model.MealType
import java.time.LocalDateTime
import java.time.LocalTime

/** 用餐提醒的固定時段，以及下一次該在什麼時候提醒。 */
object ReminderSchedule {

    val slots: List<Pair<LocalTime, MealType>> = listOf(
        LocalTime.of(8, 30) to MealType.BREAKFAST,
        LocalTime.of(12, 30) to MealType.LUNCH,
        LocalTime.of(18, 30) to MealType.DINNER,
    )

    /** 嚴格晚於 [now] 的下一個時段；今天都過了就排明天早餐。 */
    fun next(now: LocalDateTime): Pair<LocalDateTime, MealType> {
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
    }
}
