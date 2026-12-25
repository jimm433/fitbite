package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CatDayTest {
    private fun d(y: Int, m: Int, day: Int) = LocalDate.of(y, m, day).toEpochDay()

    @Test fun octoberTwentyNinth() {
        assertEquals(FriendInteraction.CAT_DAY, FriendInteraction.holidayOn(d(2027, 10, 29)))
        assertEquals("一起當隻放鬆的貓 🐱", FriendInteraction.mirrorLabel(FriendInteraction.CAT_DAY))
        assertTrue("今天國際貓咪日，你喜歡貓咪嗎？🐱" in ChatQuickLines.forFriend(null, d(2027, 10, 29), 12))
    }
}
