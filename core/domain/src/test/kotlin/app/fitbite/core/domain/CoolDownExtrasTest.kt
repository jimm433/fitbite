package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CoolDownExtrasTest {
    private val jul = java.time.LocalDate.of(2026, 7, 15).toEpochDay()
    private val dec = java.time.LocalDate.of(2026, 12, 23).toEpochDay()

    @Test fun extraButtonAndChat() {
        assertEquals(FriendInteraction.COOL_DOWN, FriendInteraction.extraGreetAllOf(14, jul))
        assertNull(FriendInteraction.extraGreetAllOf(14, dec))
        assertEquals("提醒大家多喝水消暑 🧊（2 位）", FriendInteraction.extraGreetAllText(FriendInteraction.COOL_DOWN, 2))
        assertTrue("天氣好熱，記得多喝水、待在涼快的地方 🧊" in ChatQuickLines.forFriend(null, jul, 14))
    }

    @Test fun badge() {
        val b = Achievements.evaluate(
            Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0, coolDownsSent = 5),
        )
        assertTrue(b.first { it.id == "cool_down_5" }.unlocked)
    }
}
