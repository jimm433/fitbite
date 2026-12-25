package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DogDayTest {
    private fun d(y: Int, m: Int, day: Int) = LocalDate.of(y, m, day).toEpochDay()

    @Test fun augustTwentySixth() {
        assertEquals(FriendInteraction.DOG_DAY, FriendInteraction.holidayOn(d(2027, 8, 26)))
        assertEquals("一起開心搖尾巴 🐶", FriendInteraction.mirrorLabel(FriendInteraction.DOG_DAY))
        assertTrue("今天國際狗狗日，你喜歡什麼樣的狗狗？🐶" in ChatQuickLines.forFriend(null, d(2027, 8, 26), 12))
    }
}
