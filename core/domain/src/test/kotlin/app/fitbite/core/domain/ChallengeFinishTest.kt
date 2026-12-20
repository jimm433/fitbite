package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class ChallengeFinishTest {
    @Test
    fun finishMessage() {
        val c = Challenge(
            id = "c", type = Challenge.Type.LOG, startDay = 100, days = 7, ownerUid = "a",
            members = listOf(
                Challenge.Member("a", "我", (100L..105L).toSet()),
                Challenge.Member("b", "小美", (100L..106L).toSet()),
            ),
        )
        assertEquals("一起記錄 7 天挑戰結束：全隊完成 92%，你完成了 6 / 7 天。很棒的團隊合作！", c.finishMessage("a"))
    }
}
