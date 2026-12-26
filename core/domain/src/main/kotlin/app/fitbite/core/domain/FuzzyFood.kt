package app.fitbite.core.domain

/**
 * 打錯字時的搜尋：比對字的重疊程度與順序，例如「雞胸肋」找到「雞胸肉」。
 * 只在一般搜尋找不到時使用。
 */
object FuzzyFood {
    const val THRESHOLD = 0.5

    /** 0～1，越大越像。 */
    fun score(query: String, name: String): Double {
        val q = clean(query)
        val n = clean(name)
        if (q.length < 2 || n.isEmpty()) return 0.0
        // 名稱比輸入長很多時，只要其中一段像就算；取每個等長區段裡最像的。
        val window = q.length
        val best = if (n.length <= window) {
            similarity(q, n)
        } else {
            (0..n.length - window).maxOf { similarity(q, n.substring(it, it + window)) }
        }
        // 名稱越短越可能是想找的，稍微加權。
        return best * (1 - 0.02 * (n.length - window).coerceIn(0, 10))
    }

    fun <T> best(query: String, items: List<T>, limit: Int = 8, names: (T) -> List<String>): List<T> =
        items.map { it to names(it).filter { n -> n.isNotBlank() }.maxOfOrNull { n -> score(query, n) } }
            .filter { (_, s) -> s != null && s >= THRESHOLD }
            .sortedByDescending { it.second }
            .take(limit)
            .map { it.first }

    private fun clean(s: String) = s.filterNot { it.isWhitespace() || it in "（）()，,、·-" }.lowercase()

    private fun similarity(a: String, b: String): Double = 1.0 - editDistance(a, b).toDouble() / maxOf(a.length, b.length)

    /** 編輯距離，相鄰兩字對調算 1 次。 */
    internal fun editDistance(a: String, b: String): Int {
        val d = Array(a.length + 1) { IntArray(b.length + 1) }
        for (i in 0..a.length) d[i][0] = i
        for (j in 0..b.length) d[0][j] = j
        for (i in 1..a.length) for (j in 1..b.length) {
            val cost = if (a[i - 1] == b[j - 1]) 0 else 1
            d[i][j] = minOf(d[i - 1][j] + 1, d[i][j - 1] + 1, d[i - 1][j - 1] + cost)
            if (i > 1 && j > 1 && a[i - 1] == b[j - 2] && a[i - 2] == b[j - 1]) d[i][j] = minOf(d[i][j], d[i - 2][j - 2] + 1)
        }
        return d[a.length][b.length]
    }
}
