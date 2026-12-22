package app.fitbite.core.domain

/** 聊天的快速回覆：依時間和好友今天的狀態換幾句最貼切的放前面。 */
object ChatQuickLines {

    val BASE = listOf("加油！", "今天吃什麼？", "我記錄了 ✓", "一起去走走？", "記得喝水", "晚安～")

    fun forFriend(friend: FriendStatus?, today: Long, hour: Int, lastInteraction: Long? = null): List<String> {
        val front = buildList {
            if (InteractionStreak.wantsHello(lastInteraction, today)) add("好久不見！最近好嗎？")
            if (friend != null && Birthday.isToday(friend.birthday, today)) add("生日快樂 🎂")
            if (friend != null && Birthday.daysUntil(friend.birthday, today) in 1..3) add("生日快到了，先祝你生日快樂 🎁")
            when (friend?.moodOn(today)) {
                Mood.TIRED, Mood.STRESSED -> add("辛苦了，抱一個")
                Mood.HUNGRY -> add("快去吃點好吃的！")
                Mood.GREAT -> add("看你心情很好耶 😄")
                else -> Unit
            }
            if (friend != null && friend.mealsOn(today).isNotEmpty()) add("你今天吃的看起來好好吃")
            when (hour) {
                in 5..10 -> add("早安！")
                in 11..13 -> add("午餐吃了嗎？")
                in 17..19 -> add("晚餐吃什麼？")
                else -> Unit
            }
        }
        // 晚上才說晚安。
        val base = if (hour in 21..23 || hour in 0..3) BASE else BASE - "晚安～"
        return (front + base).distinct()
    }
}
