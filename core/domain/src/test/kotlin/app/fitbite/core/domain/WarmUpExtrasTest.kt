package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WarmUpExtrasTest {
    private val dec = java.time.LocalDate.of(2026, 12, 23).toEpochDay()
    private val jul = java.time.LocalDate.of(2026, 7, 1).toEpochDay()

    @Test fun extraButton() {
        assertEquals(FriendInteraction.WARM_UP, FriendInteraction.extraGreetAllOf(8, dec))
        assertNull(FriendInteraction.extraGreetAllOf(8, jul))
        assertNull(FriendInteraction.extraGreetAllOf(8))
        assertEquals(FriendInteraction.PHONE_DOWN, FriendInteraction.extraGreetAllOf(22, dec))
        assertEquals("提醒大家穿暖一點 🧣（3 位）", FriendInteraction.extraGreetAllText(FriendInteraction.WARM_UP, 3))
    }

    @Test fun badgesAndLine() {
        val b = Achievements.evaluate(
            Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0, warmUpsSent = 5, warmUpsReceived = 5),
        )
        assertTrue(b.first { it.id == "warm_up_5" }.unlocked)
        assertTrue(b.first { it.id == "warm_up_recv_5" }.unlocked)
        assertEquals("🧣 今天有 2 位好友提醒你天冷穿暖", CareHint.warmUpLine(2))
    }
}
