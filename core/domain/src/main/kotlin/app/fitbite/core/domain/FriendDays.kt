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

    /** 今天是好友紀念日的通知標題；name 對應成為好友第幾天，沒有紀念日回 null。 */
    fun noticeTitle(days: List<Pair<String, Int?>>): String? {
        val hits = days.filter { isAnniversary(it.second) }
        if (hits.isEmpty()) return null
        if (hits.size > 1) return "今天是你和 ${hits.take(2).joinToString("、") { it.first }}${if (hits.size > 2) " 等人" else ""} 的好友紀念日 🎉"
        val (name, d) = hits.first()
        val n = d!!
        return if ((n - 1) % 365 == 0) "今天是你和 $name 成為好友滿 ${(n - 1) / 365} 年 🎉" else "今天是你和 $name 成為好友第 $n 天 🎉"
    }

    /** 前一晚提醒：tomorrowDays 是「明天」成為好友第幾天；明天沒有紀念日回 null。 */
    fun eveTitle(tomorrowDays: List<Pair<String, Int?>>): String? =
        noticeTitle(tomorrowDays)?.replaceFirst("今天", "明天")

    /** 小工具名字旁的標記：好友紀念日當天顯示 🎉。 */
    fun widgetMark(sinceDay: Long?, today: Long): String =
        if (isAnniversary(daysTogether(sinceDay, today))) " 🎉" else ""

    /** 所有好友裡，成為好友最久的是第幾天（徽章用）。 */
    fun longest(sinceDays: List<Long?>, today: Long): Int =
        sinceDays.mapNotNull { daysTogether(it, today) }.maxOrNull() ?: 0

    /** 我的卡片：最近（7 天內）的好友紀念日，例如「🎈 再 3 天是你和 阿明 成為好友第 100 天」。 */
    fun nextLine(friends: List<FriendStatus>, today: Long): String? {
        var best: Triple<Int, String, String>? = null
        for (f in friends) {
            val days = daysTogether(f.friendSinceDay, today) ?: continue
            for (ahead in 1..7) {
                val d = days + ahead
                val what = when {
                    d > 1 && (d - 1) % 365 == 0 -> "滿 ${(d - 1) / 365} 年"
                    isAnniversary(d) -> "第 $d 天"
                    else -> null
                } ?: continue
                if (best == null || ahead < best.first) best = Triple(ahead, f.name, what)
                break
            }
        }
        val (ahead, name, what) = best ?: return null
        val whenText = if (ahead == 1) "明天" else "再 $ahead 天"
        return "🎈 ${whenText}是你和 $name 成為好友$what"
    }
}
