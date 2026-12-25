package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WomensDayTest {
    private fun d(y: Int, m: Int, day: Int) = LocalDate.of(y, m, day).toEpochDay()

    @Test fun marchEighth() {
        assertEquals(FriendInteraction.WOMENS_DAY, FriendInteraction.holidayOn(d(2027, 3, 8)))
        assertEquals("也祝你今天開心 🌷", FriendInteraction.mirrorLabel(FriendInteraction.WOMENS_DAY))
        assertTrue("婦女節快樂！今天也記得對自己好一點 🌷" in ChatQuickLines.forFriend(null, d(2027, 3, 8), 12))
    }
}
