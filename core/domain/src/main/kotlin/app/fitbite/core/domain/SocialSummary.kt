package app.fitbite.core.domain

/** 徽章頁的一句互動回顧：送出、收到幾次，最常送哪一種。只算次數，不比較、不排名。 */
object SocialSummary {

    /** [sentByType] 是每種互動送出的次數（回謝不算）。 */
    fun line(sentTotal: Int, receivedTotal: Int, sentByType: Map<FriendInteraction, Int>): String? {
        if (sentTotal <= 0 && receivedTotal <= 0) return null
        val top = sentByType.filterKeys { it != FriendInteraction.THANKS }.filterValues { it > 0 }
            .maxByOrNull { it.value }?.key
        val base = "🤝 你送出 $sentTotal 次關心、收到 $receivedTotal 次"
        return if (top != null) "$base，最常送「${top.label}」" else base
    }
}
