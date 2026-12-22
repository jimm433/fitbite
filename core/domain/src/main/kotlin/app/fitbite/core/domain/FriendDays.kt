package app.fitbite.core.domain

/** 「成為好友第幾天」與好友紀念日。 */
object FriendDays {
    private val MILESTONES = setOf(7, 30, 50, 100, 200, 300, 500, 1000)

    /** 成為好友的那天算第 1 天；還沒有日期（剛接受、伺服器時間還沒回來）就回 null。 */
    fun daysTogether(sinceDay: Long?, today: Long): Int? {
        if (sinceDay == null || sinceDay > today) return null
        return (today - sinceDay + 1).toInt()
    }

    /** 今天是不是值得慶祝的好友紀念日（第 7、30、100… 天或滿週年）。 */
    fun isAnniversary(days: Int?): Boolean {
        if (days == null || days <= 1) return false
        return days in MILESTONES || (days - 1) % 365 == 0
    }

    fun label(days: Int?): String? {
        if (days == null) return null
        if (days > 1 && (days - 1) % 365 == 0) return "🎂 今天是你們成為好友滿 ${(days - 1) / 365} 年！"
        if (isAnniversary(days)) return "🎉 今天是你們成為好友第 $days 天！"
        return "成為好友第 $days 天"
    }

    /** 下一個紀念日還有幾天（1–7 天內才回傳），例如「再 3 天就是第 100 天」。 */
    fun upcomingLine(days: Int?): String? {
        if (days == null || days < 1) return null
        for (ahead in 1..7) {
            val d = days + ahead
            if (d > 1 && (d - 1) % 365 == 0) return "🎈 再 $ahead 天就滿 ${(d - 1) / 365} 年了"
            if (d in MILESTONES) return "🎈 再 $ahead 天就是成為好友第 $d 天"
        }
        return null
    }

    /** 小工具名字旁的標記：好友紀念日當天顯示 🎉。 */
    fun widgetMark(sinceDay: Long?, today: Long): String =
        if (isAnniversary(daysTogether(sinceDay, today))) " 🎉" else ""
}
