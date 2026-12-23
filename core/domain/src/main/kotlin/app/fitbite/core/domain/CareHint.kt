package app.fitbite.core.domain

/** 好友清單上方的小提示：今天有幾位好友說累了或有壓力（只看心情，不看吃多少）。 */
object CareHint {
    fun count(friends: List<FriendStatus>, today: Long): Int =
        friends.count { it.moodOn(today) in setOf(Mood.TIRED, Mood.STRESSED) }

    /** 今天說累了或有壓力的好友（可以一次送抱抱）。 */
    fun uids(friends: List<FriendStatus>, today: Long): List<String> =
        friends.filter { it.moodOn(today) in setOf(Mood.TIRED, Mood.STRESSED) }.map { it.uid }

    fun line(friends: List<FriendStatus>, today: Long): String? =
        count(friends, today).takeIf { it > 0 }?.let { "今天有 $it 位好友說累了或有壓力，送個抱抱吧 🤗" }
}
