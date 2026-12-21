package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class StickerBadgeTest {
    @Test
    fun unlocksAfterTenStickers() {
        fun badge(n: Int) = Achievements.evaluate(Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0, stickersSent = n)).first { it.id == "sticker_10" }
        assertEquals(false, badge(9).unlocked)
        assertEquals(true, badge(10).unlocked)
    }
}
