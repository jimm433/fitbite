package app.fitbite.core.domain

/** 這 7 天和好友之間的互動次數，只算次數，不看任何飲食數字。 */
object WeeklyWarmth {
    const val WINDOW_MILLIS = 7L * 24 * 60 * 60 * 1000

    data class Received(val fromName: String, val createdAtMillis: Long)

    data class Summary(
        val received: Int,
        val sent: Int,
        /** 最常來互動的好友（至少 2 次才算）。 */
        val topName: String?,
        /** 收到的筆數到了讀取上限，實際可能更多。 */
        val capped: Boolean,
    )

    fun of(received: List<Received>, sent: Int, nowMillis: Long, limit: Int = Int.MAX_VALUE): Summary {
        val recent = received.filter { it.createdAtMillis in (nowMillis - WINDOW_MILLIS)..nowMillis }
        val top = recent.groupingBy { it.fromName }.eachCount()
            .filter { it.value >= 2 }
            .maxWithOrNull(compareBy<Map.Entry<String, Int>> { it.value }.thenByDescending { it.key })
            ?.key
        return Summary(
            received = recent.size,
            sent = sent.coerceAtLeast(0),
            topName = top,
            capped = received.size >= limit && recent.size == received.size,
        )
    }

    /** 給好友頁的一句話；兩邊都是 0 就不顯示。 */
    fun line(s: Summary): String? {
        if (s.received == 0 && s.sent == 0) return null
        val got = if (s.capped) "${s.received}+" else s.received.toString()
        val base = "這 7 天收到 $got 次互動、送出 ${s.sent} 次"
        return if (s.topName != null) "$base，${s.topName} 最常來找你" else base
    }
}
