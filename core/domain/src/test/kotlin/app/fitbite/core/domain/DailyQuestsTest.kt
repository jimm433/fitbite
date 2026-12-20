package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class DailyQuestsTest {
    @Test
    fun friendQuestOnlyWithFriends() {
        assertEquals(3, DailyQuests.of(false, 0, false, false, hasFriends = false).size)
        assertEquals(4, DailyQuests.of(false, 0, false, false, hasFriends = true).size)
    }

    @Test
    fun headlineCountsDone() {
        val q = DailyQuests.of(true, 2, false, false, hasFriends = true)
        assertEquals("今天的小任務 2 / 4", DailyQuests.headline(q))
        assertEquals("今天的小任務都完成了！", DailyQuests.headline(DailyQuests.of(true, 3, true, true, true)))
    }
}
