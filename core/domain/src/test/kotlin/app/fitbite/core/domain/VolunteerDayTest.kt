package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VolunteerDayTest {
    private fun d(y: Int, m: Int, day: Int) = LocalDate.of(y, m, day).toEpochDay()

    @Test fun decemberFifth() {
        assertEquals(FriendInteraction.VOLUNTEER_DAY, FriendInteraction.holidayOn(d(2027, 12, 5)))
        assertEquals("你也是，謝謝你的幫忙 🤲", FriendInteraction.mirrorLabel(FriendInteraction.VOLUNTEER_DAY))
        assertTrue("今天國際志工日，謝謝你常常幫我 🤲" in ChatQuickLines.forFriend(null, d(2027, 12, 5), 12))
    }
}
