package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EyeRestBadgesTest {
    @Test fun badgesCardAndMemory() {
        val stats = Achievements.Stats(
            totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0,
            eyeRestsSent = 5, eyeRestsReceived = 5,
        )
        val badges = Achievements.evaluate(stats)
        assertTrue(badges.first { it.id == "eye_rest_5" }.unlocked)
        assertTrue(badges.first { it.id == "eye_rest_recv_5" }.unlocked)
        assertEquals("👀 今天有 2 位好友提醒你讓眼睛休息", CareHint.eyeRestLine(2))
        assertNull(CareHint.eyeRestLine(0))
        assertEquals(
            "📨 對方最近提醒你讓眼睛休息 2 次 👀",
            FriendMemories.eyeRestsReceived(listOf(FriendInteraction.EYE_REST, FriendInteraction.EYE_REST)),
        )
        assertNull(FriendMemories.eyeRestsReceived(listOf(FriendInteraction.EYE_REST)))
    }
}
