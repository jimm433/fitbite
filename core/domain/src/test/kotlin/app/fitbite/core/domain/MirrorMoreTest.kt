package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class MirrorMoreTest {
    @Test fun labels() {
        assertEquals("也一起開心 😄", FriendInteraction.mirrorLabel(FriendInteraction.HAPPY_TOO))
        assertEquals("也乾杯 🥤", FriendInteraction.mirrorLabel(FriendInteraction.WATER_CHEERS))
        assertEquals("也祝紀念日快樂 🎉", FriendInteraction.mirrorLabel(FriendInteraction.ANNIVERSARY))
    }
}
