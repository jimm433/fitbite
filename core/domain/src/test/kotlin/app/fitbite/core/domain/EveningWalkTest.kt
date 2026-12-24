package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EveningWalkTest {
    @Test fun weekdayEvening() {
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        val sat = LocalDate.of(2027, 3, 6).toEpochDay()
        val f = FriendStatus("a", "A", "KAKA", 1, 1, wed, null)
        assertTrue(FriendInteraction.EVENING_WALK in FriendInteraction.suggestedFor(f, wed, 19))
        assertFalse(FriendInteraction.EVENING_WALK in FriendInteraction.suggestedFor(f, sat, 19))
        assertFalse(FriendInteraction.EVENING_WALK in FriendInteraction.suggestedFor(f, wed, 15))
        assertEquals("好，一起去散步 🌙", FriendInteraction.mirrorLabel(FriendInteraction.EVENING_WALK))
        assertEquals("揪你飯後一起散散步 🌙 回一聲吧", FriendFeed.inviteLine(FriendInteraction.EVENING_WALK))
    }
}
