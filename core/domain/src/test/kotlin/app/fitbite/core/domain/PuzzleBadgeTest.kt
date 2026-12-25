package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PuzzleBadgeTest {
    @Test fun badgesHintMemory() {
        val base = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0)
        assertTrue(Achievements.evaluate(base.copy(puzzlesSent = 5)).first { it.id == "puzzle_5" }.unlocked)
        assertEquals(2, Achievements.evaluate(base.copy(puzzlesReceived = 2)).first { it.id == "puzzle_recv_5" }.current)
        assertEquals("🧩 今天有 2 位好友出謎題給你", CareHint.puzzleLine(2))
        assertNull(CareHint.puzzleLine(0))
        assertEquals("📨 對方最近出謎題給你 2 次 🧩", FriendMemories.puzzlesReceived(listOf(FriendInteraction.PUZZLE, FriendInteraction.PUZZLE)))
        assertNull(FriendMemories.puzzlesReceived(listOf(FriendInteraction.PUZZLE)))
    }
}
