package app.fitbite.core.domain

/** 「我的」卡片上：這 7 天最常互動（送或收）的好友。 */
object WeeklyBuddy {
    /** days：好友名稱 → 這 7 天有互動的天數。至少 3 天才算；同分最多列 2 位。 */
    fun line(days: Map<String, Int>): String? {
        val best = days.values.maxOrNull() ?: return null
        if (best < 3) return null
        val names = days.filterValues { it == best }.keys.sorted().take(2)
        return "🤝 這週最常互動：${names.joinToString("、")}（$best 天）"
    }

    /** 某位好友在 [today] 往前 7 天內有互動的天數。 */
    fun daysWithin(days: Set<Long>, today: Long): Int = days.count { it in (today - 6)..today }
}
