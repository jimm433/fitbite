package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HugDayTest {
    private fun d(y: Int, m: Int, day: Int) = LocalDate.of(y, m, day).toEpochDay()

    @Test fun januaryTwentyFirst() {
        assertEquals(FriendInteraction.HUG_DAY, FriendInteraction.holidayOn(d(2027, 1, 21)))
        assertEquals("也給你一個擁抱 🫂", FriendInteraction.mirrorLabel(FriendInteraction.HUG_DAY))
        assertTrue("今天國際擁抱日，隔著螢幕抱抱你 🫂" in ChatQuickLines.forFriend(null, d(2027, 1, 21), 12))
    }
}
