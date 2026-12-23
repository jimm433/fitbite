package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MirrorReplyTest {
    @Test fun labels() {
        assertEquals("也祝你聖誕快樂", FriendInteraction.mirrorLabel(FriendInteraction.XMAS))
        assertEquals("也說晚安 🌙", FriendInteraction.mirrorLabel(FriendInteraction.GOODNIGHT))
        assertEquals("擊掌回去 ✋", FriendInteraction.mirrorLabel(FriendInteraction.HIGH_FIVE))
        assertNull(FriendInteraction.mirrorLabel(FriendInteraction.CHEER))
        assertNull(FriendInteraction.mirrorLabel(FriendInteraction.THANKS))
    }
}
