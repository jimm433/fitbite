package app.fitbite.core.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HelloBadgeTest {
    @Test
    fun unlocksAfterThreeHellos() {
        fun badge(n: Int) = Achievements.evaluate(Achievements.Stats(0, emptySet(), 0, 0, hellosSent = n)).first { it.id == "hello_3" }
        assertFalse(badge(2).unlocked)
        assertTrue(badge(3).unlocked)
    }
}
