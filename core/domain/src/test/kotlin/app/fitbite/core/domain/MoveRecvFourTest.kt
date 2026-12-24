package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MoveRecvFourTest {
    private fun stats(a: Int, b: Int, c: Int, d: Int) = Achievements.Stats(
        totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0,
        stretchesReceived = a, eveningWalksReceived = b, stairsReceived = c, sunshinesReceived = d,
    )

    @Test fun allFourKinds() {
        assertTrue(Achievements.evaluate(stats(1, 1, 1, 1)).first { it.id == "move_recv_four" }.unlocked)
        val three = Achievements.evaluate(stats(2, 0, 1, 5)).first { it.id == "move_recv_four" }
        assertFalse(three.unlocked)
        assertEquals(3, three.current)
    }

    @Test fun badgeTitlesStayUnique() {
        val titles = Achievements.evaluate(stats(0, 0, 0, 0)).map { it.title }
        assertEquals(titles.size, titles.toSet().size)
    }
}
