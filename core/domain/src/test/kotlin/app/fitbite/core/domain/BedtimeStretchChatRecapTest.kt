package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BedtimeStretchChatRecapTest {
    @Test fun chatAndRecap() {
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        assertTrue("睡前一起拉拉筋再睡吧 🧘" in ChatQuickLines.forFriend(null, wed, 21))
        assertFalse("睡前一起拉拉筋再睡吧 🧘" in ChatQuickLines.forFriend(null, wed, 15))
        assertTrue(WeeklyRecap.message(3, 0, 0, bedtimeStretches = 2).contains("揪好友睡前拉筋 2 次 🧘"))
        assertFalse(WeeklyRecap.message(3, 0, 0).contains("拉筋"))
    }
}
