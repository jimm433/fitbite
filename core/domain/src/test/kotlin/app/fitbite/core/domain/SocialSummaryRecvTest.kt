package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class SocialSummaryRecvTest {
    @Test fun withReceived() {
        assertEquals(
            "🤝 你送出 2 次關心、收到 5 次，最常送「加油」，最常收到「抱抱」",
            SocialSummary.line(2, 5, mapOf(FriendInteraction.CHEER to 2), mapOf(FriendInteraction.HUG to 3, FriendInteraction.CHEER to 2)),
        )
        assertEquals(
            "🤝 你送出 0 次關心、收到 1 次，最常收到「擊掌」",
            SocialSummary.line(0, 1, emptyMap(), mapOf(FriendInteraction.HIGH_FIVE to 1)),
        )
    }
}
