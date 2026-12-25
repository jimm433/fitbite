package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EmojiDayTest {
    private fun d(y: Int, m: Int, day: Int) = LocalDate.of(y, m, day).toEpochDay()

    @Test fun julySeventeenth() {
        assertEquals(FriendInteraction.EMOJI_DAY, FriendInteraction.holidayOn(d(2027, 7, 17)))
        assertEquals("我今天的心情是 😀", FriendInteraction.mirrorLabel(FriendInteraction.EMOJI_DAY))
        assertTrue("今天世界表情符號日，用一個表情說說你的心情？😀" in ChatQuickLines.forFriend(null, d(2027, 7, 17), 12))
    }
}
