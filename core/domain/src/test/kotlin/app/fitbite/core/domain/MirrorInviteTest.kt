package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class MirrorInviteTest {
    @Test fun labels() {
        assertEquals("好呀，一起吃 🍽️", FriendInteraction.mirrorLabel(FriendInteraction.LUNCH))
        assertEquals("好呀，一起吃 🍽️", FriendInteraction.mirrorLabel(FriendInteraction.DINNER))
        assertEquals("好呀，一起走 🚶", FriendInteraction.mirrorLabel(FriendInteraction.WEEKEND_WALK))
    }
}
