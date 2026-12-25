package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class JazzDayTest {
    private fun d(y: Int, m: Int, day: Int) = LocalDate.of(y, m, day).toEpochDay()

    @Test fun aprilThirtieth() {
        assertEquals(FriendInteraction.JAZZ_DAY, FriendInteraction.holidayOn(d(2027, 4, 30)))
        assertEquals("一起聽首音樂 🎷", FriendInteraction.mirrorLabel(FriendInteraction.JAZZ_DAY))
        assertTrue("今天國際爵士樂日，最近有在聽什麼音樂嗎？🎷" in ChatQuickLines.forFriend(null, d(2027, 4, 30), 12))
    }
}
