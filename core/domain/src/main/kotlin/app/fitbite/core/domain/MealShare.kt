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
}
