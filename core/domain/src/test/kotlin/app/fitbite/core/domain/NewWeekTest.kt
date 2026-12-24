package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NewWeekTest {
    private val mon = LocalDate.of(2026, 12, 28).toEpochDay()
    private val tue = LocalDate.of(2026, 12, 29).toEpochDay()
    private val f = FriendStatus("a", "A", "KAKA", 1, 1, mon, null)

    @Test fun mondayMorning() {
        assertTrue(FriendInteraction.isMonday(mon))
        assertFalse(FriendInteraction.isMonday(tue))
        assertTrue(FriendInteraction.NEW_WEEK in FriendInteraction.suggestedFor(f, mon, 8))
        assertFalse(FriendInteraction.NEW_WEEK in FriendInteraction.suggestedFor(f, tue, 8))
        assertFalse(FriendInteraction.NEW_WEEK in FriendInteraction.suggestedFor(f, mon, 13))
        assertEquals("這週也一起加油 🌱", FriendInteraction.mirrorLabel(FriendInteraction.NEW_WEEK))
        assertEquals("謝謝，這週我們一起慢慢來 🌱", ChatQuickLines.thanksLine(listOf(FriendInteraction.NEW_WEEK)))
    }
}
