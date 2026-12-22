package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DailyQuoteTest {
    @Test
    fun sameDaySameLine() {
        assertEquals(DailyQuote.forDay(20000), DailyQuote.forDay(20000))
        assertTrue(DailyQuote.indexFor(-5) in DailyQuote.LINES.indices)
    }

    @Test
    fun rejectsUnknownIndex() {
        assertNull(DailyQuote.at(null))
        assertNull(DailyQuote.at(-1))
        assertNull(DailyQuote.at(DailyQuote.LINES.size.toLong()))
        assertEquals(DailyQuote.LINES[0], DailyQuote.at(0))
    }

    @Test
    fun noDietPressureWords() {
        val banned = listOf("瘦", "熱量", "卡路里", "體重", "少吃", "減肥")
        assertFalse(DailyQuote.LINES.any { line -> banned.any { it in line } })
    }

    @Test
    fun notInSuggestedButtons() {
        val f = FriendStatus("a", "阿明", "KAKA", 1, 0, null, null)
        assertFalse(FriendInteraction.QUOTE in FriendInteraction.suggestedFor(f, 1L, 12))
    }
}
