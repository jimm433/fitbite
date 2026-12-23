package app.fitbite.core.domain

/** 12/31 晚上的「今年和好友」小回顧：只數關心與陪伴，不提體重和熱量。 */
object YearRecap {
    /** 12/31 晚上 7–9 點、有好友時提醒一次（lastYear 是上次提醒的年份）。 */
    fun shouldShow(today: Long, hour: Int, friendCount: Int, lastYear: Int?): Boolean {
        val d = java.time.LocalDate.ofEpochDay(today)
        return friendCount > 0 && d.monthValue == 12 && d.dayOfMonth == 31 && hour in 19..21 && lastYear != d.year
    }

    /** 通知標題與內文。duoDays 是今年至少和一位好友同一天記錄的天數。sent 是送出過的關心次數，longestDays 是認識最久的好友天數。 */
    fun notice(sent: Int, friendCount: Int, longestDays: Int, duoDays: Int = 0): Pair<String, String> {
        val parts = mutableListOf("你有 $friendCount 位好友")
        if (duoDays > 0) parts += "今年有 $duoDays 天和好友一起記錄"
        if (sent > 0) parts += "送出了 $sent 次關心"
        if (longestDays >= 2) parts += "最久的好友已經認識 $longestDays 天"
        return "今年和好友 ✨" to parts.joinToString("，") + "。明年也一起好好吃飯 🎆"
    }
}
