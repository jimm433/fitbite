package app.fitbite.core.domain

/** 連續記錄天數。 */
object Streak {
    /**
     * 從今天往回數連續有紀錄的天數。今天還沒記也不算中斷，從昨天開始數，
     * 讓早上打開 App 時不會看到歸零。
     */
    fun current(loggedDays: Set<Long>, today: Long): Int {
        var day = if (today in loggedDays) today else today - 1
        var count = 0
        while (day in loggedDays) {
            count++
            day--
        }
        return count
    }
}
