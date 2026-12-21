package app.fitbite.core.domain

/**
 * 「我們的小檔案」：整理你和一位好友一路走來的點滴。只用好友本來就分享的資料和本機紀錄。
 */
object FriendMemories {

    /** 一起記錄過的日子裡，最長連續幾天。 */
    fun longestRun(days: Set<Long>): Int {
        var best = 0
        var run = 0
        var prev: Long? = null
        for (d in days.sorted()) {
            run = if (prev != null && d == prev + 1) run + 1 else 1
            if (run > best) best = run
            prev = d
        }
        return best
    }

    fun lines(friend: FriendStatus, today: Long, duoDays: Set<Long>): List<String> = buildList {
        FriendDays.daysTogether(friend.friendSinceDay, today)?.let { add("🤝 成為好友第 $it 天") }
        val together = duoDays.count { it <= today }
        if (together > 0) {
            val best = longestRun(duoDays)
            add(if (best >= 2) "📅 一起記錄過 $together 天，最長連續 $best 天" else "📅 一起記錄過 $together 天")
        } else {
            add("📅 還沒有同一天一起記錄過，今天就開始吧")
        }
        DuoStreak.of(duoDays, today).takeIf { it >= 2 }?.let { add("🔥 現在一起連續 $it 天") }
        if (!friend.paused && friend.streak > 0) add("⭐ ${friend.name} 目前連續記錄 ${friend.streak} 天")
        Birthday.parse(friend.birthday)?.let { md ->
            val until = Birthday.daysUntil(friend.birthday, today)
            val tail = when (until) {
                0 -> "（就是今天 🎂）"
                null -> ""
                else -> "（還有 $until 天）"
            }
            add("🎂 生日 ${Birthday.label(md)}$tail")
        }
    }
}
