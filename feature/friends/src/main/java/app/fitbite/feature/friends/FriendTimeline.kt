package app.fitbite.feature.friends

import app.fitbite.core.domain.ChatSticker
import app.fitbite.core.domain.FriendInteraction
import app.fitbite.core.domain.PetSnack

/** 從這支手機送出的互動，和收到的一起排在對話裡。 */
data class SentItem(
    val toUid: String,
    val type: FriendInteraction,
    val atMillis: Long,
    val food: String? = null,
    val snack: String? = null,
) {
    val text: String
        get() = when {
            type == FriendInteraction.THANKS -> "謝謝你！"
            type == FriendInteraction.RECOMMEND && !food.isNullOrBlank() -> "推薦食物：$food"
            type == FriendInteraction.SNACK -> PetSnack.fromKey(snack)?.let { "送點心：${it.display}" } ?: type.label
            else -> type.label
        }
}

/** 收到的互動在對話裡不用再寫一次對方的名字。 */
internal val InboxItem.shortText: String get() = text.removePrefix(fromName).trim()

/** 對話裡的一則：留言、收到的互動、送出的互動。 */
sealed interface TalkItem {
    val key: String
    val atMillis: Long

    data class Said(val message: ChatMessage) : TalkItem {
        override val key get() = "m-${message.id}"
        override val atMillis get() = message.createdAtMillis
    }

    /** [canReply] 是還沒回過、可以直接在這裡回的。 */
    data class Got(val item: InboxItem, val canReply: Boolean) : TalkItem {
        override val key get() = "g-${item.id}"
        override val atMillis get() = item.createdAtMillis
    }

    data class Sent(val item: SentItem) : TalkItem {
        override val key get() = "s-${item.type.name}-${item.atMillis}"
        override val atMillis get() = item.atMillis
    }
}

/** 一位好友最近的一件事，顯示在清單上。 */
data class FriendNews(val text: String, val atMillis: Long)

object FriendTimeline {
    private const val DAY = 86_400_000L

    /** 收到之後兩天內都可以回。 */
    private const val REPLY_WITHIN = 2 * DAY

    /** 晚安、擊掌這類回送同一種，其他回謝。 */
    fun replyType(type: FriendInteraction): FriendInteraction =
        if (FriendInteraction.mirrorLabel(type) != null) type else FriendInteraction.THANKS

    /** 和一位好友的所有往來，由舊到新。 */
    fun of(
        uid: String,
        messages: List<ChatMessage>,
        inbox: List<InboxItem>,
        sent: List<SentItem>,
        nowMillis: Long,
        sentToday: (FriendInteraction) -> Boolean = { false },
    ): List<TalkItem> {
        val mine = sent.filter { it.toUid == uid }
        val asked = mutableSetOf<FriendInteraction>()
        val got = inbox.filter { it.fromUid == uid }.sortedByDescending { it.createdAtMillis }.map { item ->
            val reply = replyType(item.type)
            // 同一種回覆只留最新的那一則有按鈕。
            val canReply = item.type != FriendInteraction.THANKS && asked.add(reply) &&
                nowMillis - item.createdAtMillis < REPLY_WITHIN && !sentToday(reply) &&
                mine.none { it.type == reply && it.atMillis > item.createdAtMillis }
            TalkItem.Got(item, canReply)
        }
        return (messages.map { TalkItem.Said(it) } + got + mine.map { TalkItem.Sent(it) }).sortedBy { it.atMillis }
    }

    /** 最近一件事：留言、收到的、送出的，取最新的。 */
    fun latest(uid: String, last: ChatMessage?, inbox: List<InboxItem>, sent: List<SentItem>): FriendNews? = listOfNotNull(
        last?.let { FriendNews((if (it.mine) "你：" else "") + ChatSticker.preview(it.text), it.createdAtMillis) },
        inbox.filter { it.fromUid == uid }.maxByOrNull { it.createdAtMillis }?.let { FriendNews(it.shortText, it.createdAtMillis) },
        sent.filter { it.toUid == uid }.maxByOrNull { it.atMillis }?.let { FriendNews("你：${it.text}", it.atMillis) },
    ).maxByOrNull { it.atMillis }

    /** 最後一則留言還沒看過。[readAtMillis] 是 0 表示沒開過這個聊天，只把一天內的當成新的。 */
    fun isUnread(last: ChatMessage?, readAtMillis: Long, nowMillis: Long): Boolean =
        last != null && !last.mine && last.createdAtMillis > (readAtMillis.takeIf { it > 0 } ?: (nowMillis - DAY))

    /** 兩天以前的事不佔清單的位置，改看對方今天的狀態。 */
    fun isRecent(news: FriendNews, nowMillis: Long): Boolean = nowMillis - news.atMillis < 2 * DAY
}
