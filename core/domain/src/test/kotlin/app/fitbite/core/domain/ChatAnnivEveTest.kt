package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatAnnivEveTest {
    @Test fun eve_line() {
        assertEquals("明天就是我們成為好友第 30 天了耶 🎈", ChatQuickLines.anniversaryEveLine(30))
        assertEquals("明天我們就認識滿 1 年了耶 🎈", ChatQuickLines.anniversaryEveLine(366))
        assertNull(ChatQuickLines.anniversaryEveLine(31))
    }

    @Test fun shows_in_quick_lines_day_before() {
        val today = 100L
        // 明天是第 30 天 → 今天是第 29 天 → since = today - 28
        val f = FriendStatus("a", "阿明", "KAKA", 1, 0, null, null, friendSinceDay = today - 28)
        assertTrue(ChatQuickLines.forFriend(f, today, 12).contains("明天就是我們成為好友第 30 天了耶 🎈"))
    }
}
