package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ChatAnniversaryTest {
    @Test fun line() {
        assertNull(ChatQuickLines.anniversaryLine(null))
        assertNull(ChatQuickLines.anniversaryLine(8))
        assertEquals("成為好友第 100 天快樂 🎉", ChatQuickLines.anniversaryLine(100))
        assertEquals("成為好友滿 1 年，謝謝你一直都在 🎉", ChatQuickLines.anniversaryLine(366))
    }

    @Test fun inQuickLines() {
        val f = FriendStatus("a", "阿明", "KAKA", 1, 0, null, null, friendSinceDay = 1L)
        val lines = ChatQuickLines.forFriend(f, today = 100L, hour = 15)
        assertEquals("成為好友第 100 天快樂 🎉", lines.first())
    }
}
