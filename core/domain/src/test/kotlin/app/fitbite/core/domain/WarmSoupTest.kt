package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WarmSoupTest {
    @Test fun winterEvening() {
        val jan = LocalDate.of(2027, 1, 6).toEpochDay()
        val july = LocalDate.of(2027, 7, 3).toEpochDay()
        val f = FriendStatus("a", "A", "KAKA", 1, 1, jan, null)
        assertTrue(FriendInteraction.WARM_SOUP in FriendInteraction.suggestedFor(f, jan, 18))
        assertFalse(FriendInteraction.WARM_SOUP in FriendInteraction.suggestedFor(f, jan, 12))
        assertFalse(FriendInteraction.WARM_SOUP in FriendInteraction.suggestedFor(f, july, 18))
        assertEquals("你也喝碗熱湯暖暖身 🍲", FriendInteraction.mirrorLabel(FriendInteraction.WARM_SOUP))
        assertEquals("提醒你晚餐喝碗熱湯暖暖身 🍲 回一聲吧", FriendFeed.inviteLine(FriendInteraction.WARM_SOUP))
    }
}
