package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class JellyfishDayTest {
    private fun d(y: Int, m: Int, day: Int) = LocalDate.of(y, m, day).toEpochDay()

    @Test fun novemberThird() {
        assertEquals(FriendInteraction.JELLYFISH_DAY, FriendInteraction.holidayOn(d(2027, 11, 3)))
        assertEquals("一起慢慢漂 🪼", FriendInteraction.mirrorLabel(FriendInteraction.JELLYFISH_DAY))
        assertTrue("今天世界水母日，一起放鬆一下肩膀吧 🪼" in ChatQuickLines.forFriend(null, d(2027, 11, 3), 12))
    }
}
