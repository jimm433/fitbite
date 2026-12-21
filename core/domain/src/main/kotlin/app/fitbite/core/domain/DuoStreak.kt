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

    /** 至少 2 天才顯示。 */
    fun label(streak: Int): String? = if (streak >= 2) "你們一起記錄 $streak 天 🤝" else null
}
