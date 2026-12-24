package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QuestsChatTest {
    private val today = 20000L
    private val done = FriendStatus("a", "A", "KAKA", 1, 1, today, null, questsDay = today)

    @Test fun chatAndMark() {
        assertTrue("你今天小任務都完成了耶，好厲害 ✅" in ChatQuickLines.forFriend(done, today, 12))
        assertFalse("你今天小任務都完成了耶，好厲害 ✅" in ChatQuickLines.forFriend(done.copy(questsDay = null), today, 12))
        assertEquals(" ✅", CareHint.questsMark(done, today))
        assertEquals("", CareHint.questsMark(done, today + 1))
    }
}
