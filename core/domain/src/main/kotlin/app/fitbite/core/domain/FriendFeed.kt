package app.fitbite.core.domain

/**
 * 好友今天的動態：從好友狀態整理成一則則短句（不含任何數字型的飲食資料）。
 */
object FriendFeed {

    data class Item(val uid: String, val name: String, val mascot: String, val text: String, val highlight: Boolean = false)

    /** [duoStreaks]：和每位好友一起記錄的連續天數（uid → 天數），到里程碑那天會置頂一則。 */
    fun today(friends: List<FriendStatus>, today: Long, duoStreaks: Map<String, Int> = emptyMap()): List<Item> = buildList {
        // 生日不算進度，暫停分享時也照樣提醒。
        friends.filter { Birthday.isToday(it.birthday, today) }.forEach { f ->
            add(Item(f.uid, f.name, f.mascot, "今天生日 🎂 去說聲生日快樂吧", highlight = true))
        }
        friends.filterNot { it.paused }.forEach { f ->
            duoStreaks[f.uid]?.takeIf { DuoStreak.isMilestone(it) }?.let {
                add(Item(f.uid, f.name, f.mascot, "你們一起記錄 $it 天了 🤝", highlight = true))
            }
            FriendSquad.milestoneOf(f, today)?.let { add(Item(f.uid, f.name, f.mascot, "連續記錄 $it 天了 🎉", highlight = true)) }
            val days = FriendDays.daysTogether(f.friendSinceDay, today)
            if (days == 1) add(Item(f.uid, f.name, f.mascot, "今天成為好友了，打聲招呼吧 👋", highlight = true))
            if (FriendDays.isAnniversary(days)) {
                FriendDays.label(days)?.let { add(Item(f.uid, f.name, f.mascot, it, highlight = true)) }
            }
            f.answerOn(today)?.let { add(Item(f.uid, f.name, f.mascot, "回答今日一問：$it")) }
            val meals = f.mealsOn(today)
            if (meals.isNotEmpty()) add(Item(f.uid, f.name, f.mascot, MealShare.summary(meals)))
            f.moodOn(today)?.let { add(Item(f.uid, f.name, f.mascot, "今天心情 ${it.emoji} ${it.label}")) }
            if (f.waterDoneOn(today)) add(Item(f.uid, f.name, f.mascot, "喝水達標了 💧"))
            if (f.loggedOn(today) && FriendSquad.milestoneOf(f, today) == null && meals.isEmpty()) {
                add(Item(f.uid, f.name, f.mascot, "今天有記錄 ✓"))
            }
        }
    }.sortedByDescending { it.highlight }
}
