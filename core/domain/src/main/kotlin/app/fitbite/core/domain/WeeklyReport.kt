package app.fitbite.core.domain

import kotlin.math.roundToInt

/**
 * 近 7 天（或 30 天）的熱量摘要。「達標」指落在目標的 85%～105%，
 * 吃太少不算達標，避免鼓勵過度節食。
 */
object WeeklyReport {

    data class Day(val epochDay: Long, val kcal: Int, val logged: Boolean)

    data class Summary(
        val days: List<Day>,
        val averageKcal: Int?,
        val daysInRange: Int,
        val daysTooLow: Int,
        val loggedDays: Int,
    )

    /** 90 天太多根長條，改成每 7 天一根（有記錄的日子平均），最後一根到 endDay。 */
    fun weeklyBars(days: List<Day>): List<Day> = days.asReversed().chunked(7).map { week ->
        val logged = week.filter { it.logged }
        Day(
            epochDay = week.first().epochDay,
            kcal = if (logged.isEmpty()) 0 else logged.map { it.kcal }.average().roundToInt(),
            logged = logged.isNotEmpty(),
        )
    }.asReversed()

    const val LOW = 0.85
    const val HIGH = 1.05

    /** 算平均用的日子：今天還沒吃完，算進去會把平均拉低；但只有今天有紀錄時還是用今天。 */
    fun finishedDays(logged: Collection<Long>, today: Long): Set<Long> =
        logged.filter { it != today }.toSet().ifEmpty { logged.toSet() }

    /** [today] 是真正的今天；看過去的日子時和 [endDay] 不同。 */
    fun summarize(kcalByDay: Map<Long, Double>, endDay: Long, targetKcal: Int, length: Int = 7, today: Long = endDay): Summary {
        val days = (endDay - (length - 1)..endDay).map { d ->
            val kcal = kcalByDay[d]
            Day(epochDay = d, kcal = kcal?.roundToInt() ?: 0, logged = kcal != null)
        }
        val logged = days.filter { it.logged }
        // 今天還在進行中，不算入「太少」。
        val judged = logged.filter { it.epochDay != today }
        val finished = finishedDays(logged.map { it.epochDay }, today)
        return Summary(
            days = days,
            averageKcal = if (logged.isEmpty()) null else logged.filter { it.epochDay in finished }.map { it.kcal }.average().roundToInt(),
            daysInRange = logged.count { it.kcal >= targetKcal * LOW && it.kcal <= targetKcal * HIGH },
            daysTooLow = judged.count { it.kcal < targetKcal * LOW },
            loggedDays = logged.size,
        )
    }
}
