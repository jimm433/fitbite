package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MathDayTest {
    private fun d(y: Int, m: Int, day: Int) = LocalDate.of(y, m, day).toEpochDay()

    @Test fun marchFourteenth() {
        assertEquals(FriendInteraction.MATH_DAY, FriendInteraction.holidayOn(d(2027, 3, 14)))
        assertEquals("一起動動腦 🔢", FriendInteraction.mirrorLabel(FriendInteraction.MATH_DAY))
        assertTrue("今天國際數學日，來玩個小謎題嗎？🔢" in ChatQuickLines.forFriend(null, d(2027, 3, 14), 12))
    }
}
