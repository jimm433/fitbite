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
}
