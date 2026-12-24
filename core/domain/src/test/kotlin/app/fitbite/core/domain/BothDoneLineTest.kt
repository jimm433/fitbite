package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BothDoneLineTest {
    private fun f(questsDay: Long?) = FriendStatus("a", "A", "KAKA", 1, 1, 100L, null, questsDay = questsDay)

    @Test fun line() {
        assertEquals("✅ 你們今天都完成了小任務", DailyQuests.bothDoneLine(true, f(100), 100))
        assertNull(DailyQuests.bothDoneLine(false, f(100), 100))
        assertNull(DailyQuests.bothDoneLine(true, f(99), 100))
    }
}
