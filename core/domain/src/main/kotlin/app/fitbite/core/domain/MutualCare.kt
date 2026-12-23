package app.fitbite.core.domain

/** 我們的小檔案：最近 7 天有幾天是你們互相關心（同一天你送了、對方也送了）。 */
object MutualCare {
    fun days(sent: Set<Long>, received: Set<Long>, today: Long): Int =
        ((today - 6)..today).count { it in sent && it in received }

    fun line(sent: Set<Long>, received: Set<Long>, today: Long): String? =
        days(sent, received, today).takeIf { it > 0 }?.let {
            if (it == 7) "💞 這 7 天你們每天都互相關心" else "💞 這 7 天你們有 $it 天互相關心"
        }

    /** 連續幾天互相關心（今天還沒互相關心的話從昨天往回算）。 */
    fun streak(sent: Set<Long>, received: Set<Long>, today: Long): Int {
        fun both(d: Long) = d in sent && d in received
        var d = if (both(today)) today else today - 1
        var n = 0
        while (both(d)) { n++; d-- }
        return n
    }

    /** 連續互相關心到 7、14、30 天：通知內文。 */
    fun milestoneNotice(milestones: List<Pair<String, Int>>): String? = when (milestones.size) {
        0 -> null
        1 -> "你和${milestones[0].first}連續互相關心 ${milestones[0].second} 天了 💞 跟對方擊個掌吧"
        else -> milestones.joinToString("、") { "${it.first} ${it.second} 天" } + "，你們連續互相關心好久了 💞"
    }

    /** 晚上 8–9 點提醒一次（每天最多一次）。 */
    fun shouldNotifyKeep(hour: Int, today: Long, lastDay: Long?): Boolean = hour in 20..21 && lastDay != today

    /** 連續 3 天以上互相關心、今天還沒關心對方：溫和提醒，不催。[streaks]：名字 → 連續天數。 */
    fun keepNotice(streaks: List<Pair<String, Int>>): String? {
        val list = streaks.filter { it.second >= 3 }
        return when (list.size) {
            0 -> null
            1 -> "你和${list[0].first}已經連續 ${list[0].second} 天互相關心，今天也打聲招呼吧 💞"
            else -> "你和 ${list.size} 位好友連續互相關心中，今天也打聲招呼吧 💞"
        }
    }

    /** 我的卡片：這 7 天最常互相關心的好友（3 天以上才顯示；同天數取先出現的）。 */
    fun topFriendLine(daysByName: List<Pair<String, Int>>): String? =
        daysByName.filter { it.second >= 3 }.maxByOrNull { it.second }
            ?.let { (name, d) -> "💞 這 7 天你和 $name 最常互相關心（$d 天）" }

    /** 我的卡片：跟幾位好友連續 3 天以上互相關心中。 */
    fun myCardLine(friendsOnStreak: Int): String? =
        if (friendsOnStreak > 0) "🔥 你跟 $friendsOnStreak 位好友連續互相關心中" else null

    /** 我們的小檔案：最長連續互相關心幾天（3 天以上、而且比現在的連續天數長才顯示）。 */
    fun bestLine(best: Int, current: Int): String? =
        best.takeIf { it >= 3 && it > current }?.let { "🏆 你們最長連續互相關心 $it 天" }

    /** 連續 2 天以上才顯示。 */
    fun streakLine(sent: Set<Long>, received: Set<Long>, today: Long): String? =
        streak(sent, received, today).takeIf { it >= 2 }?.let { "🔥 已經連續 $it 天互相關心" }
}
