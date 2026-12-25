package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WildlifeDayTest {
    private fun d(y: Int, m: Int, day: Int) = LocalDate.of(y, m, day).toEpochDay()

    @Test fun marchThird() {
        assertEquals(FriendInteraction.WILDLIFE_DAY, FriendInteraction.holidayOn(d(2027, 3, 3)))
        assertEquals("我也去看看身邊的花草 🦒", FriendInteraction.mirrorLabel(FriendInteraction.WILDLIFE_DAY))
        assertTrue("今天世界野生動植物日，路上有看到可愛的小動物嗎？🦒" in ChatQuickLines.forFriend(null, d(2027, 3, 3), 12))
    }
}
