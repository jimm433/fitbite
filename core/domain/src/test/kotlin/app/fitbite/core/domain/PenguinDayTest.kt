package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PenguinDayTest {
    private fun d(y: Int, m: Int, day: Int) = LocalDate.of(y, m, day).toEpochDay()

    @Test fun aprilTwentyFifth() {
        assertEquals(FriendInteraction.PENGUIN_DAY, FriendInteraction.holidayOn(d(2027, 4, 25)))
        assertEquals("一起搖搖擺擺 🐧", FriendInteraction.mirrorLabel(FriendInteraction.PENGUIN_DAY))
        assertTrue("今天世界企鵝日，你覺得企鵝哪裡最可愛？🐧" in ChatQuickLines.forFriend(null, d(2027, 4, 25), 12))
    }
}
