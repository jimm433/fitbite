package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class SummaryQuestsTest {
    @Test fun showsQuestsDone() {
        val f = FriendStatus("a", "A", "KAKA", 1, 0, 100L, null, questsDay = 100L)
        assertEquals("今天記錄了 · 小任務完成 ✅", f.summary(100))
        assertEquals("今天還沒記錄", f.copy(lastLoggedDay = 90L).summary(101))
    }
}
