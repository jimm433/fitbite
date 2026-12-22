package app.fitbite.core.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CheersBadgeTest {
    @Test
    fun unlocksAfterFiveCheers() {
        fun badge(n: Int) = Achievements.evaluate(Achievements.Stats(0, emptySet(), 0, 0, waterCheersSent = n)).first { it.id == "cheers_5" }
        assertFalse(badge(4).unlocked)
        assertTrue(badge(5).unlocked)
    }
}
