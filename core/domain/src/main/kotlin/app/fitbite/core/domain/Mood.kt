package app.fitbite.core.domain

/** 今天的心情，分享給好友看（只有當天有效）。 */
enum class Mood(val emoji: String, val label: String) {
    GREAT("😄", "很棒"),
    OK("🙂", "還不錯"),
    TIRED("😪", "有點累"),
    STRESSED("😣", "壓力大"),
    HUNGRY("🤤", "好餓"),
    ;

    companion object {
        fun fromKey(key: String?): Mood? = entries.firstOrNull { it.name == key }

        /** 只在設定當天顯示。 */
        fun today(key: String?, day: Long?, today: Long): Mood? = if (day == today) fromKey(key) else null

        /** 好友清單上方：大家今天的心情（至少 2 位分享時才顯示，依人數排）。 */
        fun boardLine(friends: List<FriendStatus>, today: Long): String? {
            val moods = friends.mapNotNull { it.moodOn(today) }
            if (moods.size < 2) return null
            val parts = moods.groupingBy { it }.eachCount().entries
                .sortedWith(compareByDescending<Map.Entry<Mood, Int>> { it.value }.thenBy { it.key.ordinal })
                .joinToString(" ") { "${it.key.emoji}×${it.value}" }
            // 分享心情的好友全都很棒：多一句開心的話。
            val cheer = if (moods.all { it == GREAT }) "，大家都很開心 ✨" else ""
            return "今天大家的心情：$parts$cheer"
        }

        /** 今天心情很棒、沒暫停分享的好友（可以一次「一起開心」）。 */
        fun greatUids(friends: List<FriendStatus>, today: Long): List<String> =
            friends.filter { !it.paused && it.moodOn(today) == GREAT }.map { it.uid }

        /** 今天說好餓、沒暫停分享的好友（可以一次提醒「好好吃一餐」）。 */
        fun hungryUids(friends: List<FriendStatus>, today: Long): List<String> =
            friends.filter { !it.paused && it.moodOn(today) == HUNGRY }.map { it.uid }

        /** 心情看板裡有人累了或有壓力：點看板就能把他們排到前面。 */
        fun boardHasCare(friends: List<FriendStatus>, today: Long): Boolean =
            friends.any { it.moodOn(today) == TIRED || it.moodOn(today) == STRESSED }

        /** 兩人今天心情一樣時的一句話；累或壓力大時改成互相打氣。 */
        fun sameLine(mine: Mood?, theirs: Mood?): String? {
            if (mine == null || mine != theirs) return null
            return when (mine) {
                TIRED, STRESSED -> "你們今天都${mine.label} ${mine.emoji}，互相打打氣吧"
                else -> "你們今天心情一樣：${mine.label} ${mine.emoji}"
            }
        }
    }
}
