package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class MemoriesReceivedTest {
    @Test fun formatsNewestFirst() {
        val lines = FriendMemories.recentReceived(listOf(98L to "小美 加油", 100L to "小美 擊掌", 99L to "小美 晚安"), 100L, limit = 2)
        assertEquals(listOf("📨 今天：小美 擊掌", "📨 昨天：小美 晚安"), lines)
        assertEquals(listOf("📨 2 天前：小美 加油"), FriendMemories.recentReceived(listOf(98L to "小美 加油"), 100L))
    }

    @Test fun notShared() {
        val text = FriendMemories.shareText("小美", listOf("🤝 成為好友第 3 天", "📨 今天：小美 擊掌"))
        assertFalse(text.contains("📨"))
    }
}
