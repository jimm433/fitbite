package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SocialSummaryTest {
    @Test fun line() {
        assertNull(SocialSummary.line(0, 0, emptyMap()))
        assertEquals("🤝 你送出 0 次關心、收到 3 次", SocialSummary.line(0, 3, emptyMap()))
        assertEquals(
            "🤝 你送出 9 次關心、收到 4 次，最常送「抱抱」",
            SocialSummary.line(9, 4, mapOf(FriendInteraction.THANKS to 7, FriendInteraction.HUG to 5, FriendInteraction.CHEER to 2)),
        )
    }
}
