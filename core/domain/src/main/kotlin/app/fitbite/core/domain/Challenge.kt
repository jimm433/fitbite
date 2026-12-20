package app.fitbite.core.domain

/**
 * 好友挑戰：一起連續記錄或一起喝水達標。是合作不是比賽，
 * 只看「大家一起完成了多少」，不排名、不比誰吃得少。
 */
data class Challenge(
    val id: String,
    val type: Type,
    val startDay: Long,
    val days: Int,
    val ownerUid: String,
    val members: List<Member>,
) {
    enum class Type(val label: String, val verb: String) {
        LOG("一起記錄", "記錄"),
        WATER("一起喝水", "喝水達標"),
        ;

        companion object {
            fun fromKey(key: String?): Type? = entries.firstOrNull { it.name == key }
        }
    }

    data class Member(val uid: String, val name: String, val doneDays: Set<Long>)

    val endDay: Long get() = startDay + days - 1

    fun isActive(today: Long): Boolean = today in startDay..endDay
    fun isFinished(today: Long): Boolean = today > endDay

    /** 挑戰的第幾天（1 起算，最多 [days]）。 */
    fun dayNumber(today: Long): Int = (today - startDay + 1).coerceIn(1, days.toLong()).toInt()

    /** 某人在挑戰期間內完成的天數。 */
    fun doneCount(member: Member): Int = member.doneDays.count { it in startDay..endDay }

    /** 全員合計完成度（0～1）。 */
    fun teamProgress(): Float {
        if (members.isEmpty()) return 0f
        val total = members.size * days
        return members.sumOf { doneCount(it) }.toFloat() / total
    }

    /** 今天大家都完成了沒。 */
    fun everyoneDone(today: Long): Boolean = members.isNotEmpty() && members.all { today in it.doneDays }

    companion object {
        val LENGTH_OPTIONS = listOf(7, 14, 21)

        /** 挑戰期間內有記錄的日子。 */
        fun logDaysInWindow(loggedDays: Set<Long>, startDay: Long, days: Int): List<Long> =
            loggedDays.filter { it in startDay until startDay + days }.sorted()
    }
}
