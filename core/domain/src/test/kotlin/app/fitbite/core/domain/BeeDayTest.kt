package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BeeDayTest {
    private fun d(y: Int, m: Int, day: Int) = LocalDate.of(y, m, day).toEpochDay()

    @Test fun mayTwentieth() {
        assertEquals(FriendInteraction.BEE_DAY, FriendInteraction.holidayOn(d(2027, 5, 20)))
        assertEquals("我也吃了一份蔬果 🐝", FriendInteraction.mirrorLabel(FriendInteraction.BEE_DAY))
        assertTrue("今天世界蜜蜂日，吃了什麼水果嗎？🐝" in ChatQuickLines.forFriend(null, d(2027, 5, 20), 12))
    }
}
