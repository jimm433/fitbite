package app.fitbite.core.domain

/** 和某位好友一起進行中的挑戰：好友卡上的一行小字（只說有沒有打勾）。 */
object ChallengeTogether {

    fun shared(challenges: List<Challenge>, friendUid: String, today: Long): List<Challenge> =
        challenges.filter { c -> c.isActive(today) && c.members.any { it.uid == friendUid } }

    fun cardLine(challenges: List<Challenge>, friendUid: String, today: Long): String? {
        val list = shared(challenges, friendUid, today)
        if (list.isEmpty()) return null
        val done = list.count { c -> c.members.any { it.uid == friendUid && today in it.doneDays } }
        val prefix = if (list.size == 1) "🏁 一起挑戰中" else "🏁 一起挑戰 ${list.size} 個"
        return when {
            done == 0 -> prefix
            done == list.size -> "$prefix · 對方今天打勾了 ✓"
            else -> "$prefix · 對方今天打勾 $done 個"
        }
    }
}
