package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ThinkingOfYouTest {
    @Test fun weekdayAfternoon() {
        val sat = LocalDate.of(2027, 3, 6).toEpochDay()
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        val f = FriendStatus("a", "A", "KAKA", 1, 1, sat, null)
        assertTrue(FriendInteraction.THINKING_OF_YOU in FriendInteraction.suggestedFor(f.copy(lastLoggedDay = wed), wed, 13))
        assertFalse(FriendInteraction.THINKING_OF_YOU in FriendInteraction.suggestedFor(f, sat, 13))
        assertFalse(FriendInteraction.THINKING_OF_YOU in FriendInteraction.suggestedFor(f.copy(lastLoggedDay = wed), wed, 9))
        assertEquals("我也想到你 💭", FriendInteraction.mirrorLabel(FriendInteraction.THINKING_OF_YOU))
        assertEquals("剛剛想到你了 💭 回一聲吧", FriendFeed.inviteLine(FriendInteraction.THINKING_OF_YOU))
    }
}
