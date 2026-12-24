package app.fitbite.core.domain

/** 徽章頁的一句互動回顧：送出、收到幾次，最常送哪一種。只算次數，不比較、不排名。 */
object SocialSummary {

    /** [sentByType] 是每種互動送出的次數（回謝不算）。 */
    fun line(
        sentTotal: Int,
        receivedTotal: Int,
        sentByType: Map<FriendInteraction, Int>,
        receivedByType: Map<FriendInteraction, Int> = emptyMap(),
    ): String? {
        if (sentTotal <= 0 && receivedTotal <= 0) return null
        val base = "🤝 你送出 $sentTotal 次關心、收到 $receivedTotal 次"
        val kinds = sentByType.count { (type, n) -> type != FriendInteraction.THANKS && n > 0 }
        val parts = listOfNotNull(
            top(sentByType)?.let { "最常送「${it.label}」" },
            top(receivedByType)?.let { "最常收到「${it.label}」" },
            kinds.takeIf { it >= KINDS_SHOWN_FROM }?.let { "已經用過 $it 種互動" },
        )
        return if (parts.isEmpty()) base else base + "，" + parts.joinToString("，")
    }

    /** 用過幾種互動，從這個數字起才顯示。 */
    const val KINDS_SHOWN_FROM = 5

    private fun top(byType: Map<FriendInteraction, Int>): FriendInteraction? =
        byType.filterKeys { it != FriendInteraction.THANKS }.filterValues { it > 0 }.maxByOrNull { it.value }?.key
}
