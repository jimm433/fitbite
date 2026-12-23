package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CoolDownTest {
    private val f = FriendStatus("a", "A", "KAKA", 1, 1, null, null)
    private val jul = java.time.LocalDate.of(2026, 7, 15).toEpochDay()
    private val dec = java.time.LocalDate.of(2026, 12, 23).toEpochDay()

    @Test fun summerAfternoonOnly() {
        assertTrue(FriendInteraction.COOL_DOWN in FriendInteraction.suggestedFor(f, jul, 14))
        assertFalse(FriendInteraction.COOL_DOWN in FriendInteraction.suggestedFor(f, jul, 9))
        assertFalse(FriendInteraction.COOL_DOWN in FriendInteraction.suggestedFor(f, dec, 14))
    }

    @Test fun replies() {
        assertEquals("提醒你天熱多喝水 🧊 回一聲吧", FriendFeed.inviteLine(FriendInteraction.COOL_DOWN))
    }
}
