package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VeggieBadgesTest {
    @Test fun badgesAndLine() {
        val b = Achievements.evaluate(
            Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0, veggiesSent = 5, veggiesReceived = 5),
        )
        assertTrue(b.first { it.id == "veggie_5" }.unlocked)
        assertTrue(b.first { it.id == "veggie_recv_5" }.unlocked)
        assertEquals("🥦 今天有 2 位好友揪你晚餐多吃青菜", CareHint.veggieLine(2))
    }
}
