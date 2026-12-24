package app.fitbite.core.domain

/**
 * 好友小隊今天的整體狀況，只看「有沒有記錄、有沒有喝水」，不看吃多少。
 */
data class FriendSquad(
    /** 有分享狀態的好友人數（暫停分享的不算）。 */
    val sharing: Int,
    val logged: Int,
    val water: Int,
    /** 今天還沒記錄的好友 uid。 */
    val notLoggedUids: List<String>,
    /** 今天喝水還沒達標的好友 uid。 */
    val notWaterUids: List<String> = emptyList(),
    /** 今天剛好達成連續天數里程碑的好友：uid → 天數。 */
    val milestones: Map<String, Int>,
    /** 今天每日小任務都完成的好友人數。 */
    val quests: Int = 0,
) {
    val allLogged: Boolean get() = sharing > 0 && logged == sharing

    /** 卡片第二行：喝水、小任務、里程碑。 */
    fun detailLine(): String = buildList {
        add("喝水達標 $water 位")
        if (sharing > 1 && quests == sharing) add("大家小任務都完成了 🎉")
        else if (quests > 0) add("小任務完成 $quests 位")
        if (milestones.isNotEmpty()) add("${milestones.size} 位今天達成里程碑")
    }.joinToString(" · ")

    /** 卡片上的一句話。 */
    fun headline(): String = when {
        sharing == 0 -> "好友都在休息中"
        allLogged -> "全員到齊！今天大家都記錄了"
        logged == 0 -> "今天還沒有人記錄，當第一個吧"
        else -> "今天 $logged / $sharing 位好友記錄了"
    }

    companion object {
        /** 會特別慶祝的連續天數。 */
        val MILESTONES = listOf(7, 14, 21, 30, 50, 100, 150, 200, 365)

        fun of(friends: List<FriendStatus>, today: Long): FriendSquad {
            val active = friends.filterNot { it.paused }
            return FriendSquad(
                sharing = active.size,
                logged = active.count { it.loggedOn(today) },
                water = active.count { it.waterDoneOn(today) },
                notLoggedUids = active.filterNot { it.loggedOn(today) }.map { it.uid },
                notWaterUids = active.filterNot { it.waterDoneOn(today) }.map { it.uid },
                milestones = active.mapNotNull { f -> milestoneOf(f, today)?.let { f.uid to it } }.toMap(),
                quests = active.count { it.questsDoneOn(today) },
            )
        }

        /** 好友今天有記錄、且連續天數剛好是里程碑時回傳天數。 */
        fun milestoneOf(friend: FriendStatus, today: Long): Int? =
            friend.streak.takeIf { !friend.paused && friend.loggedOn(today) && it in MILESTONES }

        /** 好友昨天有記錄、今天還沒，再記錄一天就到里程碑時回傳那個天數。 */
        fun nearMilestoneOf(friend: FriendStatus, today: Long): Int? {
            if (friend.paused || friend.loggedOn(today) || friend.lastLoggedDay != today - 1) return null
            return (friend.streak + 1).takeIf { it in MILESTONES }
        }
    }
}
