package app.fitbite.core.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatWarmUpTest {
    private val line = "天冷了，記得穿暖一點、喝杯溫的 🧣"

    @Test fun winterMorningOnly() {
        val dec = java.time.LocalDate.of(2026, 12, 23).toEpochDay()
        val jul = java.time.LocalDate.of(2026, 7, 1).toEpochDay()
        assertTrue(line in ChatQuickLines.forFriend(null, dec, 8))
        assertFalse(line in ChatQuickLines.forFriend(null, dec, 15))
        assertFalse(line in ChatQuickLines.forFriend(null, jul, 8))
    }
}
