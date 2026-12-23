package app.fitbite.core.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatMutualTest {
    @Test fun mutual() {
        val line = "這週我們常常互相關心耶 💞 謝謝你"
        assertTrue(line in ChatQuickLines.forFriend(null, 20000, 15, mutualDays = 3))
        assertFalse(line in ChatQuickLines.forFriend(null, 20000, 15, mutualDays = 2))
    }
}
