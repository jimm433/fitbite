package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VeggieInviteTest {
    private val f = FriendStatus("a", "A", "KAKA", 1, 1, 100L, null)

    @Test fun eveningOnly() {
        assertTrue(FriendInteraction.VEGGIE in FriendInteraction.suggestedFor(f, 100, 18))
        assertFalse(FriendInteraction.VEGGIE in FriendInteraction.suggestedFor(f, 100, 12))
        assertEquals("好，一起多吃青菜 🥦", FriendInteraction.mirrorLabel(FriendInteraction.VEGGIE))
        assertEquals("揪你晚餐多吃一份青菜 🥦 回一聲吧", FriendFeed.inviteLine(FriendInteraction.VEGGIE))
    }
}
