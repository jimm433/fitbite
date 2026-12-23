package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class BreatheTest {
    @Test fun replies() {
        assertEquals("好，一起深呼吸 🍃", FriendInteraction.mirrorLabel(FriendInteraction.BREATHE))
        assertEquals("謝謝你，深呼吸之後好多了 🍃", ChatQuickLines.thanksLine(listOf(FriendInteraction.BREATHE)))
        assertEquals("陪你一起深呼吸 🍃 回一聲吧", FriendFeed.inviteLine(FriendInteraction.BREATHE))
    }
}
