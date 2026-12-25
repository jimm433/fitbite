package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WordsComboTest {
    @Test fun threeKinds() {
        val base = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0)
        assertTrue(Achievements.evaluate(base.copy(quotesSharedSent = 1, readPagesSent = 2, journalsSent = 1)).first { it.id == "words_trio" }.unlocked)
        assertEquals(2, Achievements.evaluate(base.copy(quotesSharedReceived = 1, journalsReceived = 1)).first { it.id == "words_recv_trio" }.current)
    }
}
