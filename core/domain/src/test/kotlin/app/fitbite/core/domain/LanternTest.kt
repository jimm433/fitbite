package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class LanternTest {
    private val day = java.time.LocalDate.of(2027, 2, 20).toEpochDay()

    @Test fun lantern() {
        assertEquals(FriendInteraction.LANTERN, FriendInteraction.holidayOn(day))
        assertEquals("🏮", FriendInteraction.holidayEmoji(day))
        assertEquals("也祝你元宵快樂", FriendInteraction.mirrorLabel(FriendInteraction.LANTERN))
        assertEquals("元宵快樂，今年也一起慢慢來 🏮", ChatQuickLines.monthLine(day))
        assertEquals(FriendInteraction.LUNAR_NEW_YEAR, FriendInteraction.holidayOn(java.time.LocalDate.of(2027, 2, 8).toEpochDay()))
    }
}
