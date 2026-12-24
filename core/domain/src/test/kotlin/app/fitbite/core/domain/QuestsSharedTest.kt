package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QuestsSharedTest {
    private val today = 20000L
    private val done = FriendStatus("a", "A", "KAKA", 1, 1, today, null, questsDay = today)

    @Test fun shared() {
        assertTrue(done.questsDoneOn(today))
        assertFalse(done.copy(paused = true).questsDoneOn(today))
        assertFalse(done.questsDoneOn(today + 1))
        assertNull(DailyQuests.friendsDoneLine(0))
        assertEquals("✅ 今天有 2 位好友也完成了小任務", DailyQuests.friendsDoneLine(2))
        assertTrue(FriendFeed.today(listOf(done), today).any { it.text == "今天的小任務都完成了 ✅ 幫對方拍拍手吧" })
    }
}
