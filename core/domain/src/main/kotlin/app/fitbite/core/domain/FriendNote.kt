package app.fitbite.core.domain

/** 自己幫好友記的小備註（例如「不吃辣」「喜歡珍奶」），只存在自己手機。 */
object FriendNote {
    const val MAX = 60

    /** 合併多餘空白、限制長度；空的就代表「沒有備註」。 */
    fun clean(raw: String?): String? =
        raw?.trim()?.replace(Regex("\\s+"), " ")?.take(MAX)?.trim()?.takeIf { it.isNotEmpty() }

    /** 「我們的小檔案」裡的一行。 */
    fun line(note: String?): String? = clean(note)?.let { "📝 備註：$it" }
}
