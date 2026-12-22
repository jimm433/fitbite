package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class ChallengeLastDayTest {
    private val c = Challenge(
        id = "c", type = Challenge.Type.WATER, startDay = 100L, days = 7, ownerUid = "a",
        members = listOf(Challenge.Member("a", "我", emptySet())),
    )

    @Test fun label() {
        assertEquals("第 3 天", c.dayLabel(102L))
        assertEquals("最後一天 💪", c.dayLabel(106L))
        assertEquals("一起喝水 最後一天 💪 · 今天 0/1 人", c.widgetLine(106L))
    }
}
