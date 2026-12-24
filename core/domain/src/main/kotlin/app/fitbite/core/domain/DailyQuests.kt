package app.fitbite.core.domain

/**
 * 每日小任務：三件輕鬆的小事，只看「有沒有做」，不看吃多少。
 */
object DailyQuests {

    data class Quest(val id: String, val title: String, val done: Boolean)

    fun of(
        loggedBreakfast: Boolean,
        loggedMeals: Int,
        waterDone: Boolean,
        sentFriendInteraction: Boolean,
        hasFriends: Boolean,
    ): List<Quest> = buildList {
        add(Quest("breakfast", "記錄早餐", loggedBreakfast))
        add(Quest("two_meals", "記錄至少兩餐", loggedMeals >= 2))
        add(Quest("water", "喝水達標", waterDone))
        if (hasFriends) add(Quest("friend", "幫一位朋友加油", sentFriendInteraction))
    }

    /** 今天也完成小任務的好友人數。 */
    fun friendsDoneLine(n: Int): String? = if (n > 0) "✅ 今天有 $n 位好友也完成了小任務" else null

    /** 通知內文：今天和哪些好友都完成了小任務；沒有就不通知。 */
    fun togetherNotice(names: List<String>): String? = when {
        names.isEmpty() -> null
        names.size <= 2 -> "你和${names.joinToString("、")}今天都完成了小任務，幫對方拍拍手吧"
        else -> "你和${names.take(2).joinToString("、")}等 ${names.size} 位好友今天都完成了小任務，幫大家拍拍手吧"
    }

    /** 好友詳情：今天我和這位好友都完成了小任務。 */
    fun bothDoneLine(meDone: Boolean, friend: FriendStatus, today: Long): String? =
        if (meDone && friend.questsDoneOn(today)) "✅ 你們今天都完成了小任務" else null

    /** 連續幾天跟好友一起完成小任務（算法同 [Streak.current]，今天還沒完成不算中斷）；2 天以上才顯示。 */
    fun togetherStreakLine(togetherDays: Set<Long>, today: Long): String? =
        Streak.current(togetherDays, today).takeIf { it >= 2 }?.let { "🤝 已經連續 $it 天跟好友一起完成小任務" }

    fun headline(quests: List<Quest>): String {
        val done = quests.count { it.done }
        return when (done) {
            quests.size -> "今天的小任務都完成了！"
            0 -> "今天的小任務"
            else -> "今天的小任務 $done / ${quests.size}"
        }
    }
}
