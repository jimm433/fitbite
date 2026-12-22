package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NextAnniversaryTest {
    private fun f(name: String, since: Long?) = FriendStatus(name, name, "KAKA", 1, 0, null, null, friendSinceDay = since)

    @Test fun nearest() {
        // 今天 100：阿明第 97 天（再 3 天第 100 天）、小美第 29 天（明天第 30 天）。
        val list = listOf(f("阿明", 4L), f("小美", 72L), f("阿華", null))
        assertEquals("🎈 明天是你和 小美 成為好友第 30 天", FriendDays.nextLine(list, 100L))
        assertEquals("🎈 再 3 天是你和 阿明 成為好友第 100 天", FriendDays.nextLine(listOf(f("阿明", 4L)), 100L))
        assertNull(FriendDays.nextLine(listOf(f("阿華", 50L)), 100L))
    }
}
