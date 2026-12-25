package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChessDayTest {
    private fun d(y: Int, m: Int, day: Int) = LocalDate.of(y, m, day).toEpochDay()

    @Test fun julyTwentieth() {
        assertEquals(FriendInteraction.CHESS_DAY, FriendInteraction.holidayOn(d(2027, 7, 20)))
        assertEquals("來下一盤 ♟️", FriendInteraction.mirrorLabel(FriendInteraction.CHESS_DAY))
        assertTrue("今天國際象棋日，你喜歡玩什麼桌遊呢？♟️" in ChatQuickLines.forFriend(null, d(2027, 7, 20), 12))
    }
}
