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

    fun headline(quests: List<Quest>): String {
        val done = quests.count { it.done }
        return when (done) {
            quests.size -> "今天的小任務都完成了！"
            0 -> "今天的小任務"
            else -> "今天的小任務 $done / ${quests.size}"
        }
    }
}
