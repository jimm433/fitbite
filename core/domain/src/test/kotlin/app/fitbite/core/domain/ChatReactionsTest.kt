package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatReactionsTest {
    @Test fun onlyAfterFriendMessage() {
        assertEquals(ChatQuickLines.REACTIONS, ChatQuickLines.reactionsFor(true))
        assertTrue(ChatQuickLines.reactionsFor(false).isEmpty())
        assertTrue(ChatQuickLines.reactionsFor(null).isEmpty())
    }
}
