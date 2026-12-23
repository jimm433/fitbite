package app.fitbite.core.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatAskTest {
    private val today = 20000L
    private val line = "今天的每日一問你會怎麼回答？💭"

    @Test fun askLine() {
        val f = FriendStatus("a", "A", "KAKA", 1, 1, today, null)
        assertTrue(line in ChatQuickLines.forFriend(f, today, 15, myAnswer = "麵"))
        assertFalse(line in ChatQuickLines.forFriend(f, today, 15))
        assertFalse(line in ChatQuickLines.forFriend(f.copy(answer = "飯", answerDay = today), today, 15, myAnswer = "麵"))
    }
}
