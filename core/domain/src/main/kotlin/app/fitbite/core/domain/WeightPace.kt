package app.fitbite.core.domain

/**
 * 減重速度檢查：近 4 週每週掉超過體重 1% 就溫和提醒。
 * 只提醒「太快」，不對變胖或變慢說教。
 */
object WeightPace {

    data class TooFast(val kgPerWeek: Double, val percentPerWeek: Double)

    private const val WINDOW_DAYS = 28
    private const val MIN_SPAN_DAYS = 14
    private const val MIN_POINTS = 3
    const val MAX_PERCENT_PER_WEEK = 1.0

    /** [history] 為 (epochDay, kg)，由舊到新。 */
    fun check(history: List<Pair<Long, Double>>): TooFast? {
        val last = history.lastOrNull() ?: return null
        val recent = history.filter { it.first >= last.first - WINDOW_DAYS }
        if (recent.size < MIN_POINTS) return null
        val first = recent.first()
        val span = last.first - first.first
        if (span < MIN_SPAN_DAYS || first.second <= 0) return null
        val kgPerWeek = (first.second - last.second) / span * 7
        val percent = kgPerWeek / first.second * 100
        return if (percent > MAX_PERCENT_PER_WEEK) TooFast(kgPerWeek, percent) else null
    }
}
