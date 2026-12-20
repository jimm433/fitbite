package app.fitbite.core.domain

/** 自己幫好友取的暱稱（只存在自己手機）。 */
object FriendNickname {
    const val MAX = 20

    /** 去掉多餘空白、限制長度；空的就代表「不用暱稱」。 */
    fun clean(raw: String?): String? =
        raw?.trim()?.replace(Regex("\\s+"), " ")?.take(MAX)?.trim()?.takeIf { it.isNotEmpty() }

    /** 有暱稱用暱稱，沒有就用對方自己取的名稱。 */
    fun display(name: String, nickname: String?): String = clean(nickname) ?: name
}
