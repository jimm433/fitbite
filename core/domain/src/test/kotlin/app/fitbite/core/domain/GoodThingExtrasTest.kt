package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GoodThingExtrasTest {
    private fun badges(sent: Int, recv: Int) = Achievements.evaluate(
        Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0, goodThingsSent = sent, goodThingsReceived = recv),
    )

    @Test fun badgesAtFive() {
        assertFalse(badges(4, 4).first { it.id == "good_thing_5" }.unlocked)
        assertTrue(badges(5, 0).first { it.id == "good_thing_5" }.unlocked)
        assertTrue(badges(0, 5).first { it.id == "good_thing_recv_5" }.unlocked)
    }

    @Test fun cardLine() {
        assertEquals("🌟 今天有 1 位好友想聽你的小確幸", CareHint.goodThingLine(1))
        assertNull(CareHint.goodThingLine(0))
    }
}
