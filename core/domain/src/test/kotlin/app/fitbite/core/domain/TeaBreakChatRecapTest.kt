package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TeaBreakChatRecapTest {
    @Test fun chatAndRecap() {
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        val sat = LocalDate.of(2027, 3, 6).toEpochDay()
        assertTrue("下午了，一起泡杯茶休息一下？🍵" in ChatQuickLines.forFriend(null, wed, 15))
        assertFalse("下午了，一起泡杯茶休息一下？🍵" in ChatQuickLines.forFriend(null, sat, 15))
        assertTrue(WeeklyRecap.message(3, 0, 0, teaBreaks = 2).contains("揪好友喝茶 2 次 🍵"))
        assertFalse(WeeklyRecap.message(3, 0, 0).contains("喝茶"))
    }
}
