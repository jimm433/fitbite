package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class MemoriesShareTest {
    @Test fun shareTextSkipsPrivateNote() {
        val text = FriendMemories.shareText("阿明", listOf("📝 備註：不吃辣", "🤝 成為好友第 10 天"))
        assertEquals("我和 阿明 在 FitBite 的小檔案：\n🤝 成為好友第 10 天", text)
    }
}
