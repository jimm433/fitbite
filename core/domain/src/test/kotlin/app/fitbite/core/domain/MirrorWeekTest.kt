package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class MirrorWeekTest {
    @Test fun labels() {
        assertEquals("也謝謝你這週 💛", FriendInteraction.mirrorLabel(FriendInteraction.WEEK_THANKS))
        assertEquals("我也是，好有默契 😆", FriendInteraction.mirrorLabel(FriendInteraction.SAME_MEAL))
    }
}
