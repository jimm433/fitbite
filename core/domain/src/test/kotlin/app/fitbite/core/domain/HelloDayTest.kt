package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HelloDayTest {
    private fun d(y: Int, m: Int, day: Int) = LocalDate.of(y, m, day).toEpochDay()

    @Test fun novemberTwentyFirst() {
        assertEquals(FriendInteraction.HELLO_DAY, FriendInteraction.holidayOn(d(2027, 11, 21)))
        assertEquals("哈囉哈囉，你也辛苦了 👋", FriendInteraction.mirrorLabel(FriendInteraction.HELLO_DAY))
        assertTrue("今天世界問候日，哈囉！最近過得好嗎 👋" in ChatQuickLines.forFriend(null, d(2027, 11, 21), 12))
    }
}
