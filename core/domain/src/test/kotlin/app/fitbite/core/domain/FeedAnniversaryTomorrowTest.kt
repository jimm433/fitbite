package app.fitbite.core.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FeedAnniversaryTomorrowTest {
    private val today = 1000L
    private fun friend(days: Int) = FriendStatus("a", "阿明", "KAKA", 1, 0, null, null, friendSinceDay = today - days + 1)

    @Test fun dayBeforeHundred() {
        assertTrue(FriendFeed.today(listOf(friend(99)), today).any { it.text == "明天就是你們成為好友第 100 天 🎈" })
    }

    @Test fun dayBeforeOneYear() {
        assertTrue(FriendFeed.today(listOf(friend(365)), today).any { it.text == "明天就是你們成為好友滿 1 年 🎈" })
    }

    @Test fun ordinaryDay() {
        assertFalse(FriendFeed.today(listOf(friend(50)), today).any { it.text.startsWith("明天就是") })
    }
}
