package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ChallengeTeamStreakTest {
    private fun c(a: Set<Long>, b: Set<Long>) = Challenge(
        "c", Challenge.Type.LOG, startDay = 100, days = 7, ownerUid = "a",
        members = listOf(Challenge.Member("a", "A", a), Challenge.Member("b", "B", b)),
    )

    @Test fun countsBackFromTodayOrYesterday() {
        val ch = c(setOf(100, 101, 102, 103), setOf(101, 102, 103))
        assertEquals(3, ch.allDoneStreak(103))
        // 今天 104 還沒到齊：從昨天算。
        assertEquals(3, ch.allDoneStreak(104))
        assertEquals("全員連續到齊 3 天 🔥", ch.allDoneStreakLabel(104))
    }

    @Test fun brokenOrShort() {
        val ch = c(setOf(100, 102), setOf(100, 102))
        assertEquals(1, ch.allDoneStreak(102))
        assertNull(ch.allDoneStreakLabel(102))
        assertEquals(0, ch.allDoneStreak(104))
    }
}

class ChallengeWidgetStreakTest {
    @Test fun widgetShowsStreak() {
        val ch = Challenge(
            "c", Challenge.Type.LOG, startDay = 100, days = 7, ownerUid = "a",
            members = listOf(Challenge.Member("a", "A", setOf(100, 101)), Challenge.Member("b", "B", setOf(100, 101))),
        )
        assertEquals("一起記錄 第 2 天 · 今天 2/2 人 🙌 · 🔥2", ch.widgetLine(101))
        assertEquals("一起記錄 第 3 天 · 今天 0/2 人 · 🔥2", ch.widgetLine(102))
    }
}

class ChallengeTeamDoneFragmentTest {
    @Test fun fragment() {
        val ch = Challenge(
            "c", Challenge.Type.LOG, startDay = 100, days = 7, ownerUid = "a",
            members = listOf(Challenge.Member("a", "A", setOf(100, 101, 102)), Challenge.Member("b", "B", setOf(101, 102))),
        )
        assertEquals("「一起記錄」第 3 天（連續 2 天全員到齊）", ch.teamDoneFragment(102))
        assertEquals("「一起記錄」第 2 天", ch.teamDoneFragment(101))
    }
}
