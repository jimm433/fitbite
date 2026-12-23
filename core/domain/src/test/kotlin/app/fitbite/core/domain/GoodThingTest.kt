package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GoodThingTest {
    private val f = FriendStatus("a", "A", "KAKA", 1, 1, null, null)

    @Test fun eveningOnly() {
        val day = 4L + 7 * 3000
        assertTrue(FriendInteraction.GOOD_THING in FriendInteraction.suggestedFor(f, day, 19))
        assertTrue(FriendInteraction.GOOD_THING in FriendInteraction.suggestedFor(f, day + 5, 20))
        assertFalse(FriendInteraction.GOOD_THING in FriendInteraction.suggestedFor(f, day, 18))
        assertFalse(FriendInteraction.GOOD_THING in FriendInteraction.suggestedFor(f, day, 21))
    }

    @Test fun replies() {
        assertEquals("好，跟你說一件今天的好事 🌟", FriendInteraction.mirrorLabel(FriendInteraction.GOOD_THING))
        assertEquals("今天的小確幸，就是收到你的訊息 🌟", ChatQuickLines.thanksLine(listOf(FriendInteraction.GOOD_THING)))
        assertEquals("想聽你今天的小確幸 🌟 回一聲吧", FriendFeed.inviteLine(FriendInteraction.GOOD_THING))
    }
}
