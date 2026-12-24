package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class SleepDayTest {
    private fun d(y: Int, m: Int, day: Int) = LocalDate.of(y, m, day).toEpochDay()

    @Test fun fridayBeforeMarchEquinox() {
        // 2027/3/19（週五）是世界睡眠日；3/12 和 3/26 不是。
        assertEquals(FriendInteraction.SLEEP_DAY, FriendInteraction.holidayOn(d(2027, 3, 19)))
        assertNotEquals(FriendInteraction.SLEEP_DAY, FriendInteraction.holidayOn(d(2027, 3, 12)))
        assertNotEquals(FriendInteraction.SLEEP_DAY, FriendInteraction.holidayOn(d(2027, 3, 26)))
        assertEquals(FriendInteraction.HAPPINESS_DAY, FriendInteraction.holidayOn(d(2027, 3, 20)))
        assertEquals("今天世界睡眠日，今晚一起早點睡吧 💤", ChatQuickLines.monthLine(d(2027, 3, 19)))
        assertEquals("好，今晚一起早點睡 💤", FriendInteraction.mirrorLabel(FriendInteraction.SLEEP_DAY))
    }
}
