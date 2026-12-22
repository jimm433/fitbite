package app.fitbite.core.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatWaterBadgeTest {
    @Test fun waterAndBadge() {
        val f = FriendStatus("a", "阿明", "KAKA", 1, 0, null, 10L, badge = "duo_3", badgeDay = 10L)
        val lines = ChatQuickLines.forFriend(f, today = 10L, hour = 15)
        assertTrue("今天喝水達標耶 💧" in lines)
        assertTrue("恭喜拿到新徽章 🏅" in lines)
        val old = ChatQuickLines.forFriend(f, today = 11L, hour = 15)
        assertFalse("今天喝水達標耶 💧" in old)
        assertFalse("恭喜拿到新徽章 🏅" in old)
    }
}
