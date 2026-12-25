package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CheerWordsComboTest {
    @Test fun fourKinds() {
        val base = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0)
        val sent = base.copy(praisesSent = 1, clapsSent = 2, goodLucksSent = 1, hugsSent = 3)
        assertTrue(Achievements.evaluate(sent).first { it.id == "cheer_words_four" }.unlocked)
        assertEquals(2, Achievements.evaluate(base.copy(praisesReceived = 1, hugsReceived = 1)).first { it.id == "cheer_words_recv_four" }.current)
    }
}
