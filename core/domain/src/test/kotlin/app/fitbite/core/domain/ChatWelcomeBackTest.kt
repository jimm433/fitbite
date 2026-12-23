package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class ChatWelcomeBackTest {
    @Test fun welcomeBackLineComesFirst() {
        val lines = ChatQuickLines.forFriend(null, 100, 15, welcomedBack = true)
        assertEquals("歡迎回來！一起慢慢來 😊", lines.first())
    }

    @Test fun noLineByDefault() {
        assertFalse(ChatQuickLines.forFriend(null, 100, 15).contains("歡迎回來！一起慢慢來 😊"))
    }
}
