package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SunshineTest {
    private val f = FriendStatus("a", "A", "KAKA", 1, 1, null, null)

    @Test fun weekdayNoonOnly() {
        val monday = 4L + 7 * 3000
        val saturday = 2L + 7 * 3000
        assertTrue(FriendInteraction.SUNSHINE in FriendInteraction.suggestedFor(f, monday, 12))
        assertFalse(FriendInteraction.SUNSHINE in FriendInteraction.suggestedFor(f, monday, 15))
        assertFalse(FriendInteraction.SUNSHINE in FriendInteraction.suggestedFor(f, saturday, 12))
    }

    @Test fun replies() {
        assertEquals("好，一起曬太陽 🌤️", FriendInteraction.mirrorLabel(FriendInteraction.SUNSHINE))
        assertEquals("好，我也出去曬曬太陽 🌤️", ChatQuickLines.thanksLine(listOf(FriendInteraction.SUNSHINE)))
        assertEquals("揪你午休出去曬曬太陽 🌤️ 回一聲吧", FriendFeed.inviteLine(FriendInteraction.SUNSHINE))
    }
}
