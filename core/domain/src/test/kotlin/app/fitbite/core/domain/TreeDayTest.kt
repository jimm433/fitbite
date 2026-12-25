package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TreeDayTest {
    private fun d(y: Int, m: Int, day: Int) = LocalDate.of(y, m, day).toEpochDay()

    @Test fun marchTwelfth() {
        assertEquals(FriendInteraction.TREE_DAY, FriendInteraction.holidayOn(d(2027, 3, 12)))
        assertEquals("一起種點綠意 🌲", FriendInteraction.mirrorLabel(FriendInteraction.TREE_DAY))
        assertTrue("今天植樹節，身邊有喜歡的植物嗎？🌲" in ChatQuickLines.forFriend(null, d(2027, 3, 12), 12))
    }
}
