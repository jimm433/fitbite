package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LiteracyDayTest {
    private fun d(y: Int, m: Int, day: Int) = LocalDate.of(y, m, day).toEpochDay()

    @Test fun septemberEighth() {
        assertEquals(FriendInteraction.LITERACY_DAY, FriendInteraction.holidayOn(d(2027, 9, 8)))
        assertEquals("也寫一句給你 ✏️", FriendInteraction.mirrorLabel(FriendInteraction.LITERACY_DAY))
        assertTrue("今天國際識字日，最近有寫下什麼話嗎？✏️" in ChatQuickLines.forFriend(null, d(2027, 9, 8), 12))
    }
}
