package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KindActTest {
    @Test fun weekendMorning() {
        val sat = LocalDate.of(2027, 3, 6).toEpochDay()
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        val f = FriendStatus("a", "A", "KAKA", 1, 1, sat, null)
        assertTrue(FriendInteraction.KIND_ACT in FriendInteraction.suggestedFor(f, sat, 11))
        assertFalse(FriendInteraction.KIND_ACT in FriendInteraction.suggestedFor(f.copy(lastLoggedDay = wed), wed, 11))
        assertFalse(FriendInteraction.KIND_ACT in FriendInteraction.suggestedFor(f, sat, 9))
        assertEquals("我也來做一件 💝", FriendInteraction.mirrorLabel(FriendInteraction.KIND_ACT))
        assertEquals("約你今天一起做一件小善事 💝 回一聲吧", FriendFeed.inviteLine(FriendInteraction.KIND_ACT))
    }
}
