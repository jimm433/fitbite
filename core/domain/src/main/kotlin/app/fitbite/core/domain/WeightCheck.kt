package app.fitbite.core.domain

import kotlin.math.abs

/** 記體重前看一下數字合不合理：跟最近一次差太多，多半是打錯。只提醒，不擋。 */
object WeightCheck {
    private const val RECENT_DAYS = 30
    private const val JUMP_KG = 4.0

    /** [history] 是 (epochDay, kg)。回傳跟離 [day] 最近那筆的差；看起來正常時是 null。 */
    fun jump(history: List<Pair<Long, Double>>, day: Long, kg: Double): Double? {
        val near = history.filter { it.first != day && abs(it.first - day) <= RECENT_DAYS }.minByOrNull { abs(it.first - day) } ?: return null
        return (kg - near.second).takeIf { abs(it) >= JUMP_KG }
    }
}
