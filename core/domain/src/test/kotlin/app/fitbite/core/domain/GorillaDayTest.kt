package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GorillaDayTest {
    private fun d(y: Int, m: Int, day: Int) = LocalDate.of(y, m, day).toEpochDay()

    @Test fun septemberTwentyFourth() {
        assertEquals(FriendInteraction.GORILLA_DAY, FriendInteraction.holidayOn(d(2027, 9, 24)))
        assertEquals("一起溫柔又強壯 🦍", FriendInteraction.mirrorLabel(FriendInteraction.GORILLA_DAY))
        assertTrue("今天世界大猩猩日，給自己一個大大的擁抱吧 🦍" in ChatQuickLines.forFriend(null, d(2027, 9, 24), 12))
    }
}
