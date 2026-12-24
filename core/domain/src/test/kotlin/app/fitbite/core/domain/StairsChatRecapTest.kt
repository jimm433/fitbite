package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StairsChatRecapTest {
    @Test fun chatAndRecap() {
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        val sat = LocalDate.of(2027, 3, 6).toEpochDay()
        assertTrue("等等一起走一段樓梯吧 🪜" in ChatQuickLines.forFriend(null, wed, 10))
        assertFalse("等等一起走一段樓梯吧 🪜" in ChatQuickLines.forFriend(null, sat, 10))
        assertTrue(WeeklyRecap.message(3, 0, 0, stairs = 4).contains("揪好友走樓梯 4 次 🪜"))
        assertFalse(WeeklyRecap.message(3, 0, 0).contains("樓梯"))
    }
}
