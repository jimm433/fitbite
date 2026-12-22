package app.fitbite.core.domain

/** 「我們的小檔案」裡的一起記錄小日曆：最近幾週，週一開頭。 */
object DuoCalendar {
    /**
     * 回傳 [weeks] 週，每週 7 格（週一到週日）。
     * true = 兩人都有記錄、false = 沒有、null = 還沒到的日子。
     */
    fun weeks(duoDays: Set<Long>, today: Long, weeks: Int = 4): List<List<Boolean?>> {
        // 1970-01-01 是星期四：epochDay + 3 取 7 的餘數就是週一 = 0。
        val dayOfWeek = Math.floorMod(today + 3, 7L)
        val thisMonday = today - dayOfWeek
        val firstMonday = thisMonday - 7L * (weeks - 1)
        return (0 until weeks).map { w ->
            (0 until 7).map { d ->
                val day = firstMonday + 7L * w + d
                if (day > today) null else day in duoDays
            }
        }
    }
}
