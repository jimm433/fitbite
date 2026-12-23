package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WarmUpTest {
    private val f = FriendStatus("a", "A", "KAKA", 1, 1, null, null)
    private val dec = java.time.LocalDate.of(2026, 12, 23).toEpochDay()
    private val jul = java.time.LocalDate.of(2026, 7, 1).toEpochDay()

    @Test fun winterMorningOnly() {
        assertTrue(FriendInteraction.WARM_UP in FriendInteraction.suggestedFor(f, dec, 8))
        assertFalse(FriendInteraction.WARM_UP in FriendInteraction.suggestedFor(f, dec, 15))
        assertFalse(FriendInteraction.WARM_UP in FriendInteraction.suggestedFor(f, jul, 8))
    }

    @Test fun replies() {
        assertEquals("你也要穿暖喔 🧣", FriendInteraction.mirrorLabel(FriendInteraction.WARM_UP))
        assertEquals("謝謝提醒，我有穿暖，你也是喔 🧣", ChatQuickLines.thanksLine(listOf(FriendInteraction.WARM_UP)))
        assertEquals("提醒你天冷穿暖一點 🧣 回一聲吧", FriendFeed.inviteLine(FriendInteraction.WARM_UP))
    }
}
