package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class BookDayTest {
    private fun d(y: Int, m: Int, day: Int) = LocalDate.of(y, m, day).toEpochDay()

    @Test fun aprilTwentyThird() {
        assertEquals(FriendInteraction.BOOK_DAY, FriendInteraction.holidayOn(d(2027, 4, 23)))
        assertEquals(FriendInteraction.EARTH_DAY, FriendInteraction.holidayOn(d(2027, 4, 22)))
        assertEquals("好，今晚一起看幾頁書 📖", FriendInteraction.mirrorLabel(FriendInteraction.BOOK_DAY))
    }
}
