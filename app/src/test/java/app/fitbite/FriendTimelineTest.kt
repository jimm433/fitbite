package app.fitbite

import app.fitbite.core.domain.FriendInteraction
import app.fitbite.feature.friends.ChatMessage
import app.fitbite.feature.friends.FriendTimeline
import app.fitbite.feature.friends.InboxItem
import app.fitbite.feature.friends.SentItem
import app.fitbite.feature.friends.TalkItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FriendTimelineTest {
    private val hour = 3_600_000L
    private val now = 1_000 * hour

    private fun got(id: String, type: FriendInteraction, hoursAgo: Long, from: String = "a") =
        InboxItem(id, from, "小安", "CAT", type, now - hoursAgo * hour, read = true)

    private fun replyable(inbox: List<InboxItem>, sent: List<SentItem> = emptyList(), sentToday: (FriendInteraction) -> Boolean = { false }) =
        FriendTimeline.of("a", emptyList(), inbox, sent, now, sentToday).filterIsInstance<TalkItem.Got>().filter { it.canReply }.map { it.item.id }

    @Test
    fun `everything with one friend is in time order`() {
        val items = FriendTimeline.of(
            "a",
            listOf(ChatMessage("m", true, "嗨", now - 2 * hour)),
            listOf(got("1", FriendInteraction.CHEER, 3), got("2", FriendInteraction.CHEER, 1, from = "b")),
            listOf(SentItem("a", FriendInteraction.THANKS, now - hour), SentItem("b", FriendInteraction.POKE, now)),
            now,
        )
        assertEquals(listOf("g-1", "m-m", "s-THANKS-${now - hour}"), items.map { it.key })
    }

    @Test
    fun `only the newest of the same reply has a button`() {
        assertEquals(listOf("2"), replyable(listOf(got("1", FriendInteraction.CHEER, 5), got("2", FriendInteraction.CHEER, 1))))
    }

    @Test
    fun `replied, old and thank-you items have no button`() {
        val cheer = got("1", FriendInteraction.CHEER, 3)
        val reply = FriendTimeline.replyType(FriendInteraction.CHEER)
        assertTrue(replyable(listOf(cheer), listOf(SentItem("a", reply, now - hour))).isEmpty())
        assertTrue(replyable(listOf(cheer), sentToday = { it == reply }).isEmpty())
        assertTrue(replyable(listOf(got("1", FriendInteraction.CHEER, 49))).isEmpty())
        assertTrue(replyable(listOf(got("1", FriendInteraction.THANKS, 1))).isEmpty())
    }

    @Test
    fun `latest news picks the newest of messages and interactions`() {
        val last = ChatMessage("m", true, "好啊", now - 2 * hour)
        assertEquals("你：好啊", FriendTimeline.latest("a", last, listOf(got("1", FriendInteraction.CHEER, 3)), emptyList())?.text)
        assertEquals(now - hour, FriendTimeline.latest("a", last, listOf(got("1", FriendInteraction.CHEER, 1)), emptyList())?.atMillis)
        assertNull(FriendTimeline.latest("a", null, emptyList(), emptyList()))
    }

    @Test
    fun `unread only counts messages from the friend after the last read`() {
        val theirs = ChatMessage("m", false, "嗨", now - 2 * hour)
        assertTrue(FriendTimeline.isUnread(theirs, now - 3 * hour, now))
        assertFalse(FriendTimeline.isUnread(theirs, now - hour, now))
        assertFalse(FriendTimeline.isUnread(theirs.copy(mine = true), now - 3 * hour, now))
        // 沒開過的聊天只把一天內的當成新的。
        assertTrue(FriendTimeline.isUnread(theirs, 0, now))
        assertFalse(FriendTimeline.isUnread(theirs.copy(createdAtMillis = now - 30 * hour), 0, now))
        assertFalse(FriendTimeline.isUnread(null, 0, now))
    }
}
