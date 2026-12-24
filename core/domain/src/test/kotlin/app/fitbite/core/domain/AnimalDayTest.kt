package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AnimalDayTest {
    private fun d(y: Int, m: Int, day: Int) = LocalDate.of(y, m, day).toEpochDay()

    @Test fun octoberFourth() {
        assertEquals(FriendInteraction.ANIMAL_DAY, FriendInteraction.holidayOn(d(2027, 10, 4)))
        assertEquals("我的夥伴也跟你問好 🐾", FriendInteraction.mirrorLabel(FriendInteraction.ANIMAL_DAY))
        assertTrue("今天世界動物日，你的夥伴今天好嗎 🐾" in ChatQuickLines.forFriend(null, d(2027, 10, 4), 12))
    }
}
