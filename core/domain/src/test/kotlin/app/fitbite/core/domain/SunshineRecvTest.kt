package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SunshineRecvTest {
    private fun badge(n: Int) = Achievements.evaluate(
        Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0, sunshinesReceived = n),
    ).first { it.id == "sunshine_recv_5" }

    @Test fun badgeAtFive() {
        assertFalse(badge(4).unlocked)
        assertTrue(badge(5).unlocked)
    }

    @Test fun cardLine() {
        assertEquals("🌤️ 今天有 2 位好友揪你午休出去曬太陽", CareHint.sunshineLine(2))
        assertNull(CareHint.sunshineLine(0))
    }
}
