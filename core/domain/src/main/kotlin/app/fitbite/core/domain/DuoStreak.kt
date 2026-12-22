package app.fitbite.core.domain

/** 我和一位好友「同一天都有記錄」連續幾天。只看有沒有記錄，不看吃多少。 */
object DuoStreak {
    /** 連續天數：今天兩人都記了就算到今天，今天還沒湊齊就從昨天往回數。 */
    fun of(bothLoggedDays: Set<Long>, today: Long): Int {
        var day = if (today in bothLoggedDays) today else today - 1
        var count = 0
        while (day in bothLoggedDays) {
            count++
            day--
        }
        return count
    }

    private val MILESTONES = setOf(3, 7, 14, 30, 50, 100, 200, 365)

    /** 值得通知一下的天數。 */
    fun isMilestone(streak: Int): Boolean = streak in MILESTONES

    /** 最近 7 天（舊 → 今天）哪幾天兩人都有記錄。 */
    fun week(bothLoggedDays: Set<Long>, today: Long): List<Boolean> = (6 downTo 0).map { (today - it) in bothLoggedDays }

    /** 好友卡上的小點點：●＝一起記錄；一天都沒有就不顯示。 */
    fun weekLine(week: List<Boolean>): String? {
        val n = week.count { it }
        if (n == 0) return null
        return "這 7 天一起記錄 " + week.joinToString("") { if (it) "●" else "○" } + " $n/7"
    }

    /** 至少 2 天才顯示。 */
    fun label(streak: Int): String? = if (streak >= 2) "你們一起記錄 $streak 天 🤝" else null

    /** 晚上提醒：好友今天記了、自己還沒，記一下就能延續（至少一起 3 天才提醒）。 */
    fun atRiskLine(name: String, streak: Int): String? =
        if (streak >= 3) "$name 今天記錄了，你也記一下，你們就一起記錄 ${streak + 1} 天了 🔥" else null
}
