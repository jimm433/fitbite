package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FruitTest {
    @Test fun hoursAndReplies() {
        assertTrue(15 in FriendInteraction.FRUIT_HOURS)
        assertFalse(17 in FriendInteraction.FRUIT_HOURS)
        assertEquals("好，一起吃水果 🍎", FriendInteraction.mirrorLabel(FriendInteraction.FRUIT))
        assertEquals("好呀，我也去吃點水果 🍎", ChatQuickLines.thanksLine(listOf(FriendInteraction.FRUIT)))
    }
}
