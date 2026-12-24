package app.fitbite.core.domain

import org.junit.Assert.assertTrue
import org.junit.Test

class ChatBothDoneTest {
    private val f = FriendStatus("a", "A", "KAKA", 1, 1, 100L, null, questsDay = 100L)

    @Test fun lines() {
        assertTrue("我們今天小任務都完成了，明天也一起 🤝" in ChatQuickLines.forFriend(f, 100, 12, myQuestsDone = true))
        assertTrue("你今天小任務都完成了耶，好厲害 ✅" in ChatQuickLines.forFriend(f, 100, 12))
    }
}
