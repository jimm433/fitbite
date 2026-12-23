package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GoodLuckExtrasTest {
    private val monday = 4L + 7 * 3000
    private val saturday = 2L + 7 * 3000

    @Test fun extras() {
        val b = Achievements.evaluate(
            Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0, goodLucksSent = 5, goodLucksReceived = 5),
        )
        assertTrue(b.first { it.id == "good_luck_5" }.unlocked)
        assertTrue(b.first { it.id == "good_luck_recv_5" }.unlocked)
        assertEquals("🍀 今天有 3 位好友祝你一切順利", CareHint.goodLuckLine(3))
        assertTrue("今天也祝你一切順利 🍀" in ChatQuickLines.forFriend(null, monday, 8))
        assertFalse("今天也祝你一切順利 🍀" in ChatQuickLines.forFriend(null, saturday, 8))
    }
}
