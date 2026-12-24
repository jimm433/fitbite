package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CallFamilyChatRecapTest {
    @Test fun chatAndRecap() {
        val sat = LocalDate.of(2027, 3, 6).toEpochDay()
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        val line = "週末有空記得打給家人喔 📞"
        assertTrue(line in ChatQuickLines.forFriend(null, sat, 15))
        assertFalse(line in ChatQuickLines.forFriend(null, wed, 15))
        assertTrue(WeeklyRecap.message(3, 0, 0, familyCalls = 1).contains("提醒好友打給家人 1 次 📞"))
        assertFalse(WeeklyRecap.message(3, 0, 0).contains("家人"))
    }
}
