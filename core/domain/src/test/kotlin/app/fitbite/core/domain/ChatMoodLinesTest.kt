package app.fitbite.core.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatMoodLinesTest {
    private val t = 20000L
    private fun lines(mood: String) = ChatQuickLines.forFriend(
        FriendStatus("a", "A", "KAKA", 1, 1, t, null, mood = mood, moodDay = t), t, 15,
    )

    @Test fun perMood() {
        assertTrue("今天早點休息喔 🌙" in lines("TIRED"))
        assertFalse("壓力大的時候，記得深呼吸 🍃" in lines("TIRED"))
        assertTrue("壓力大的時候，記得深呼吸 🍃" in lines("STRESSED"))
        assertTrue("今天還不錯就好 🙂" in lines("OK"))
    }
}
