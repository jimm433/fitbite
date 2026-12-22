package app.fitbite.core.domain

/** 「我的」卡片上：最近 7 天收到好友的哪些互動。只算次數，不排名、不比較。 */
object ReceivedWeek {
    /** 不列出的類型（回謝是對自己的回應，不算「收到的溫暖」）。 */
    private val SKIP = setOf(FriendInteraction.THANKS)

    fun line(types: List<FriendInteraction>): String? {
        val counts = types.filterNot { it in SKIP }.groupingBy { it }.eachCount()
        if (counts.isEmpty()) return null
        val total = counts.values.sum()
        val top = counts.entries.sortedWith(compareByDescending<Map.Entry<FriendInteraction, Int>> { it.value }.thenBy { it.key.ordinal })
            .take(3)
            .joinToString("、") { "${it.key.label} ${it.value}" }
        return "💌 這 7 天收到 $total 次好友互動：$top"
    }

    /** senders：這 7 天每則互動的送出者名字（不含回謝）。最多的那位至少 3 次才顯示；同分最多 2 位。 */
    fun topSender(senders: List<String>): String? {
        val counts = senders.filter { it.isNotBlank() }.groupingBy { it }.eachCount()
        val best = counts.values.maxOrNull() ?: return null
        if (best < 3) return null
        val names = counts.filterValues { it == best }.keys.sorted().take(2)
        return "💛 這 7 天最常關心你：${names.joinToString("、")}（$best 次）"
    }
}
