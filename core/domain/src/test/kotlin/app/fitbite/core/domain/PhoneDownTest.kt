package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PhoneDownTest {
    @Test fun hoursAndReplies() {
        assertTrue(22 in FriendInteraction.PHONE_DOWN_HOURS)
        assertFalse(21 in FriendInteraction.PHONE_DOWN_HOURS)
        assertEquals("好，一起放下手機 📵", FriendInteraction.mirrorLabel(FriendInteraction.PHONE_DOWN))
        assertEquals("好，我也準備放下手機了，晚安 📵", ChatQuickLines.thanksLine(listOf(FriendInteraction.PHONE_DOWN)))
    }
}
