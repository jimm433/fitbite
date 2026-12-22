package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertTrue
import org.junit.Test

class BirthdaySoonFeedTest {
    private val today = LocalDate.of(2026, 12, 22).toEpochDay()
    private fun friend(bd: String) = FriendStatus("a", "阿明", "KAKA", 1, 0, null, null, birthday = bd)

    @Test
    fun tomorrowAndFewDaysAhead() {
        assertTrue(FriendFeed.today(listOf(friend("12-23")), today).any { it.text == "明天生日 🎂 記得送上祝福" })
        assertTrue(FriendFeed.today(listOf(friend("12-25")), today).any { it.text == "再 3 天就是生日了 🎂" })
    }

    @Test
    fun nothingWhenFarAway() {
        assertTrue(FriendFeed.today(listOf(friend("12-30")), today).none { it.text.contains("生日") })
    }
}
