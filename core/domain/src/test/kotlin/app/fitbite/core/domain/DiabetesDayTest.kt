package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class DiabetesDayTest {
    private fun d(y: Int, m: Int, day: Int) = LocalDate.of(y, m, day).toEpochDay()

    @Test fun novemberFourteenth() {
        assertEquals(FriendInteraction.DIABETES_DAY, FriendInteraction.holidayOn(d(2027, 11, 14)))
        assertEquals(FriendInteraction.KINDNESS_DAY, FriendInteraction.holidayOn(d(2027, 11, 13)))
        assertEquals("好，今天一起多喝白開水 💙", FriendInteraction.mirrorLabel(FriendInteraction.DIABETES_DAY))
    }
}
