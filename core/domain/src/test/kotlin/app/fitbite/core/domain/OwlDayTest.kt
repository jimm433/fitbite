package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OwlDayTest {
    private fun d(y: Int, m: Int, day: Int) = LocalDate.of(y, m, day).toEpochDay()

    @Test fun novemberThird() {
        assertEquals(FriendInteraction.OWL_DAY, FriendInteraction.holidayOn(d(2027, 8, 4)))
        assertEquals("今晚一起早點睡 🦉", FriendInteraction.mirrorLabel(FriendInteraction.OWL_DAY))
        assertTrue("今天國際貓頭鷹日，今晚一起早點睡吧 🦉" in ChatQuickLines.forFriend(null, d(2027, 8, 4), 12))
    }
}
