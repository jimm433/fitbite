package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ToleranceDayTest {
    private fun d(y: Int, m: Int, day: Int) = LocalDate.of(y, m, day).toEpochDay()

    @Test fun novemberSixteenth() {
        assertEquals(FriendInteraction.TOLERANCE_DAY, FriendInteraction.holidayOn(d(2027, 11, 16)))
        assertEquals("互相接納 🧡", FriendInteraction.mirrorLabel(FriendInteraction.TOLERANCE_DAY))
        assertTrue("今天國際包容日，也對自己溫柔一點吧 🧡" in ChatQuickLines.forFriend(null, d(2027, 11, 16), 12))
    }
}
