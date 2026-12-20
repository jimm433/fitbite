package app.fitbite.core.domain

/**
 * 好友間的「連續記錄」排行。只比習慣（連續幾天有記錄），不比吃多少、瘦多少。
 * 同天數同名次；暫停分享的好友不列入。
 */
object StreakRanking {

    data class Entry(val uid: String, val name: String, val streak: Int, val rank: Int, val isMe: Boolean)

    /** 最後記錄日超過昨天就不算連續。 */
    fun activeStreak(streak: Int, lastLoggedDay: Long?, today: Long): Int =
        if (lastLoggedDay != null && lastLoggedDay >= today - 1) streak else 0

    fun of(me: FriendStatus?, friends: List<FriendStatus>, today: Long): List<Entry> {
        val people = buildList {
            me?.let { add(it to true) }
            friends.filterNot { it.paused }.forEach { add(it to false) }
        }
        val sorted = people
            .map { (s, isMe) -> Triple(s, isMe, activeStreak(s.streak, s.lastLoggedDay, today)) }
            .sortedWith(compareByDescending<Triple<FriendStatus, Boolean, Int>> { it.third }.thenBy { it.first.name })
        var rank = 0
        var prev = -1
        return sorted.mapIndexed { i, (s, isMe, streak) ->
            if (streak != prev) {
                rank = i + 1
                prev = streak
            }
            Entry(s.uid, s.name, streak, rank, isMe)
        }
    }
}
