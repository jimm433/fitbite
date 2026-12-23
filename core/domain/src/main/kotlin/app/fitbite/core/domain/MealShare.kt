package app.fitbite.core.domain

/**
 * 分享今天吃了什麼給好友：只有餐點名稱，不含熱量或份量。
 * 使用者每次自己按才分享，只在當天顯示。
 */
object MealShare {
    const val MAX_ITEMS = 6
    private const val MAX_NAME = 16

    /** 整理成要分享的名稱：去重、太長截斷、最多 [MAX_ITEMS] 個。 */
    fun names(entries: List<String>): List<String> =
        entries.map { it.trim() }.filter { it.isNotEmpty() }
            .map { if (it.length > MAX_NAME) it.take(MAX_NAME) + "…" else it }
            .distinct()
            .take(MAX_ITEMS)

    fun summary(names: List<String>): String = "今天吃了：" + names.joinToString("、")

    /** 兩邊都分享了、而且吃到同樣東西（名稱一樣，不分大小寫與空白）。 */
    fun common(mine: List<String>, theirs: List<String>): List<String> {
        fun key(s: String) = s.trim().lowercase().replace(Regex("\\s+"), "")
        val theirKeys = theirs.map(::key).toSet()
        return mine.filter { it.isNotBlank() && key(it) in theirKeys }.distinctBy(::key).map { it.trim() }.take(3)
    }

    fun commonLine(common: List<String>): String? =
        if (common.isEmpty()) null else "你們今天都吃了 " + common.joinToString("、")

    /** 今天有分享餐點、還沒按讚的好友。 */
    fun likable(friends: List<FriendStatus>, today: Long, liked: (String) -> Boolean): List<String> =
        friends.filter { it.mealsOn(today).isNotEmpty() && !liked(it.uid) }.map { it.uid }
}
