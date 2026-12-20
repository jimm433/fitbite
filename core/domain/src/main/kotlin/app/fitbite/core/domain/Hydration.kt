package app.fitbite.core.domain

import kotlin.math.roundToInt

/** 每日喝水目標：體重 × 30 ml，取 50 的倍數，限制在 1500～4000 ml。 */
object Hydration {
    const val CUP_ML = 250

    fun goalMl(weightKg: Double): Int = ((weightKg * 30 / 50).roundToInt() * 50).coerceIn(1500, 4000)

    /** 喝水提醒只在 9:00～21:00 之間。 */
    const val REMIND_START_MIN = 9 * 60
    const val REMIND_END_MIN = 21 * 60

    /**
     * 是否該提醒喝水：依時間算出「到現在大概該喝多少」，落後超過一杯才提醒；
     * 已經達標或不在提醒時段就不吵。
     */
    fun shouldRemind(minuteOfDay: Int, drankMl: Int, goalMl: Int): Boolean {
        if (minuteOfDay !in REMIND_START_MIN..REMIND_END_MIN || drankMl >= goalMl) return false
        val fraction = (minuteOfDay - REMIND_START_MIN).toDouble() / (REMIND_END_MIN - REMIND_START_MIN)
        val expected = goalMl * fraction
        return drankMl < expected - CUP_ML
    }
}
