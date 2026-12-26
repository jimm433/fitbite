package app.fitbite.core.domain

import app.fitbite.core.model.DayClock

/** 連續記錄天數。 */
object Streak {

    /** 每 7 天可以有一天「休息日」，漏記一天不會中斷連續（休息日本身不算天數）。 */
    const val REST_EVERY_DAYS = 7

    /**
     * 從今天往回數連續有紀錄的天數。今天還沒記也不算中斷，從昨天開始數，
     * 讓早上打開 App 時不會看到歸零。中間漏了單獨一天、且離上一次休息日至少
     * [REST_EVERY_DAYS] 天時當作休息日，不中斷，避免因為一天沒記就有壓力。
     * [trips] 旅行的日子沒記也不中斷，但不算天數。
     */
    fun current(loggedDays: Set<Long>, today: Long, trips: List<LongRange> = DayClock.trips): Int {
        var day = if (today in loggedDays) today else today - 1
        var count = 0
        var lastRest: Long? = null
        while (true) {
            if (day in loggedDays) {
                count++
                day--
            } else if (trips.any { day in it }) {
                day--
            } else if (day - 1 in loggedDays && (lastRest == null || lastRest - day >= REST_EVERY_DAYS)) {
                lastRest = day
                day--
            } else {
                break
            }
        }
        return count
    }

    /** 好友顯示用：最後記錄日在這天之後才算還在連續中（含一天休息日）。 */
    fun stillActive(lastLoggedDay: Long?, today: Long): Boolean = lastLoggedDay != null && lastLoggedDay >= today - 2
}
