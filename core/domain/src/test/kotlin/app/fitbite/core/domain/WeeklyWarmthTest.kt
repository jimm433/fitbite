package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WeeklyWarmthTest {
    private val now = 1_000_000_000_000L
    private val day = 24L * 60 * 60 * 1000

    @Test
    fun countsOnlyLastSevenDays() {
        val items = listOf(
            WeeklyWarmth.Received("小明", now - day),
            WeeklyWarmth.Received("小明", now - 2 * day),
            WeeklyWarmth.Received("阿華", now - 3 * day),
            WeeklyWarmth.Received("阿華", now - 8 * day),
        )
        val s = WeeklyWarmth.of(items, sent = 4, nowMillis = now)
        assertEquals(3, s.received)
        assertEquals("小明", s.topName)
        assertFalse(s.capped)
        assertEquals("這 7 天收到 3 次互動、送出 4 次，小明 最常來找你", WeeklyWarmth.line(s))
    }

    @Test
    fun noTopFriendWithSingleVisits() {
        val s = WeeklyWarmth.of(listOf(WeeklyWarmth.Received("小明", now)), sent = 0, nowMillis = now)
        assertNull(s.topName)
        assertEquals("這 7 天收到 1 次互動、送出 0 次", WeeklyWarmth.line(s))
    }

    @Test
    fun hiddenWhenNothing() {
        assertNull(WeeklyWarmth.line(WeeklyWarmth.of(emptyList(), 0, now)))
    }

    @Test
    fun marksCappedWhenAllLoadedAreRecent() {
        val items = List(30) { WeeklyWarmth.Received("小明", now - it) }
        val s = WeeklyWarmth.of(items, sent = 1, nowMillis = now, limit = 30)
        assertTrue(s.capped)
        assertTrue(WeeklyWarmth.line(s)!!.startsWith("這 7 天收到 30+ 次"))
    }
}
