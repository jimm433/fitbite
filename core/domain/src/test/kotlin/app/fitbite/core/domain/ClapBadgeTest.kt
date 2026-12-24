package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ClapBadgeTest {
    @Test fun badgesAndLine() {
        val b = Achievements.evaluate(
            Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0, clapsSent = 5, clapsReceived = 5),
        )
        assertTrue(b.first { it.id == "clap_5" }.unlocked)
        assertTrue(b.first { it.id == "clap_recv_5" }.unlocked)
        assertEquals("👏 今天有 1 位好友幫你拍拍手", CareHint.clapLine(1))
    }
}
