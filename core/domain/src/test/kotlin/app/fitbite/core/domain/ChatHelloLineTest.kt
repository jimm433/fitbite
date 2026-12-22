package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class ChatHelloLineTest {
    @Test fun longGapPutsHelloFirst() {
        assertEquals("好久不見！最近好嗎？", ChatQuickLines.forFriend(null, 100L, 15, lastInteraction = 90L).first())
    }

    @Test fun recentOrUnknownHasNoHello() {
        assertFalse("好久不見！最近好嗎？" in ChatQuickLines.forFriend(null, 100L, 15, lastInteraction = 99L))
        assertFalse("好久不見！最近好嗎？" in ChatQuickLines.forFriend(null, 100L, 15))
    }
}
