package app.fitbite.core.domain

/** 底部「好友」分頁上的未讀數字。 */
object InboxBadge {
    fun label(unread: Int): String? = when {
        unread <= 0 -> null
        unread > 9 -> "9+"
        else -> unread.toString()
    }
}
