package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AnimalTalkChatRecapTest {
    @Test fun chatAndRecap() {
        val sat = LocalDate.of(2027, 3, 13).toEpochDay()
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        val line = "你最喜歡什麼動物呢？🐨"
        assertTrue(line in ChatQuickLines.forFriend(null, wed, 13))
        assertFalse(line in ChatQuickLines.forFriend(null, sat, 13))
        assertTrue(WeeklyRecap.message(3, 0, 0, animalTalks = 2).contains("跟好友聊喜歡的動物 2 次 🐨"))
        assertFalse(WeeklyRecap.message(3, 0, 0).contains("動物"))
    }
}
