package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WindDayTest {
    private fun d(y: Int, m: Int, day: Int) = LocalDate.of(y, m, day).toEpochDay()

    @Test fun juneFifteenth() {
        assertEquals(FriendInteraction.WIND_DAY, FriendInteraction.holidayOn(d(2027, 6, 15)))
        assertEquals("一起出去吹吹風 🌬️", FriendInteraction.mirrorLabel(FriendInteraction.WIND_DAY))
        assertTrue("今天世界風日，要不要一起出去吹吹風 🌬️" in ChatQuickLines.forFriend(null, d(2027, 6, 15), 12))
    }
}
