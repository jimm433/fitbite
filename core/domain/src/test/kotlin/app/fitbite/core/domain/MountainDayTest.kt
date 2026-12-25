package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MountainDayTest {
    private fun d(y: Int, m: Int, day: Int) = LocalDate.of(y, m, day).toEpochDay()

    @Test fun decemberEleventh() {
        assertEquals(FriendInteraction.MOUNTAIN_DAY, FriendInteraction.holidayOn(d(2027, 12, 11)))
        assertEquals("改天一起去走走 ⛰️", FriendInteraction.mirrorLabel(FriendInteraction.MOUNTAIN_DAY))
        assertTrue("今天國際山岳日，你有喜歡的步道嗎？⛰️" in ChatQuickLines.forFriend(null, d(2027, 12, 11), 12))
    }
}
