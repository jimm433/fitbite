package app.fitbite.core.model

import java.time.LocalDate
import java.time.LocalDateTime

/**
 * 「今天」的定義。一般人半夜 12 點換日；夜班的人可以把一天改成從下午開始，
 * 半夜吃的東西才會算在同一天。設定由 App 啟動時載入（見 core:data 的 RoutineStore）。
 */
object DayClock {
    /** 一天從幾點開始，0 是半夜 12 點。 */
    @Volatile
    var startHour: Int = 0

    /** 旅行的日子（含頭尾，epochDay）；過去的也留著，連續記錄才接得起來。 */
    @Volatile
    var trips: List<LongRange> = emptyList()

    fun dayOf(at: LocalDateTime, startHour: Int = this.startHour): LocalDate = at.minusHours(startHour.toLong()).toLocalDate()

    fun today(): LocalDate = dayOf(LocalDateTime.now())

    /**
     * 換算成一般作息的鐘點，用來判斷現在該吃哪一餐。
     * 夜班（中午以後才開始一天）把起床當作早上 6 點，其他照原本的時間。
     */
    fun routineHour(hour: Int, startHour: Int = this.startHour): Int =
        if (startHour < 12) hour else (hour - startHour + 6 + 24) % 24

    fun routineHour(): Int = routineHour(LocalDateTime.now().hour)

    fun isTravelling(day: Long = today().toEpochDay()): Boolean = trips.any { day in it }
}
