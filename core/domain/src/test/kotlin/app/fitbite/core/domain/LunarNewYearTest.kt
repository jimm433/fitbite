package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LunarNewYearTest {
    private fun d(y: Int, m: Int, day: Int) = java.time.LocalDate.of(y, m, day).toEpochDay()

    @Test fun eveToThirdDay() {
        assertFalse(FriendInteraction.isLunarNewYear(d(2027, 2, 4)))
        assertTrue(FriendInteraction.isLunarNewYear(d(2027, 2, 5)))
        assertTrue(FriendInteraction.isLunarNewYear(d(2027, 2, 8)))
        assertFalse(FriendInteraction.isLunarNewYear(d(2027, 2, 9)))
        assertTrue(FriendInteraction.isLunarNewYear(d(2028, 1, 26)))
    }

    @Test fun holidayAndExtras() {
        val day = d(2027, 2, 6)
        assertEquals(FriendInteraction.LUNAR_NEW_YEAR, FriendInteraction.holidayOn(day))
        assertEquals("🧧", FriendInteraction.holidayEmoji(day))
        assertEquals("也祝你新春快樂", FriendInteraction.mirrorLabel(FriendInteraction.LUNAR_NEW_YEAR))
        assertEquals("今天收到 3 份新春祝福 🧧", FriendInteraction.holidayReceivedLine(FriendInteraction.LUNAR_NEW_YEAR, 3))
        assertEquals("新春快樂，過年也別忘了好好吃飯 🧧", ChatQuickLines.monthLine(day))
        val f = FriendStatus("u", "小美", "KAKA", 1, 1, day, null)
        assertTrue(FriendInteraction.LUNAR_NEW_YEAR in FriendInteraction.suggestedFor(f, day, 12))
        assertNull(FriendInteraction.holidayOn(d(2027, 3, 1)))
    }
}
