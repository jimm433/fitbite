package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FamilyDayTest {
    private fun d(y: Int, m: Int, day: Int) = LocalDate.of(y, m, day).toEpochDay()

    @Test fun mayFifteenth() {
        assertEquals(FriendInteraction.FAMILY_DAY, FriendInteraction.holidayOn(d(2027, 5, 15)))
        assertEquals("也祝你家人都好 🏡", FriendInteraction.mirrorLabel(FriendInteraction.FAMILY_DAY))
        assertTrue("今天國際家庭日，記得跟家人說聲愛你 🏡" in ChatQuickLines.forFriend(null, d(2027, 5, 15), 12))
    }
}
