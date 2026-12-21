package app.fitbite.core.domain

import java.time.LocalDate
import java.time.MonthDay
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BirthdayTest {
    private fun day(y: Int, m: Int, d: Int) = LocalDate.of(y, m, d).toEpochDay()

    @Test
    fun parse_acceptsCommonFormats() {
        assertEquals(MonthDay.of(3, 14), Birthday.parse("3/14"))
        assertEquals(MonthDay.of(3, 14), Birthday.parse("03-14"))
        assertEquals(MonthDay.of(3, 14), Birthday.parse("0314"))
        assertEquals(MonthDay.of(3, 14), Birthday.parse("3月14日"))
        assertEquals(MonthDay.of(2, 29), Birthday.parse("2/29"))
    }

    @Test
    fun parse_rejectsInvalid() {
        assertNull(Birthday.parse(""))
        assertNull(Birthday.parse(null))
        assertNull(Birthday.parse("13/1"))
        assertNull(Birthday.parse("2/30"))
        assertNull(Birthday.parse("abc"))
    }

    @Test
    fun myLine_countsWishes() {
        assertEquals("🎂 生日快樂！今天收到 3 則好友祝福", Birthday.myLine(3))
        assertEquals("🎂 生日快樂！今天好好犒賞自己", Birthday.myLine(0))
    }

    @Test
    fun key_isZeroPadded() {
        assertEquals("03-04", Birthday.key(MonthDay.of(3, 4)))
    }

    @Test
    fun daysUntil_wrapsToNextYear() {
        assertEquals(0, Birthday.daysUntil("12-21", day(2026, 12, 21)))
        assertEquals(1, Birthday.daysUntil("12-22", day(2026, 12, 21)))
        assertEquals(364, Birthday.daysUntil("12-20", day(2026, 12, 21)))
        assertEquals(11, Birthday.daysUntil("01-01", day(2026, 12, 21)))
    }

    @Test
    fun leapDay_fallsOnFeb28InCommonYears() {
        assertTrue(Birthday.isToday("02-29", day(2027, 2, 28)))
        assertTrue(Birthday.isToday("02-29", day(2028, 2, 29)))
        assertFalse(Birthday.isToday("02-29", day(2028, 2, 28)))
    }

    @Test
    fun friendLine_onlyWithinAWeek() {
        val today = day(2026, 12, 21)
        assertEquals("🎂 今天是 小明 的生日！", Birthday.friendLine("小明", "12-21", today))
        assertEquals("🎂 明天是 小明 的生日", Birthday.friendLine("小明", "12-22", today))
        assertEquals("🎂 小明 的生日在 7 天後", Birthday.friendLine("小明", "12-28", today))
        assertNull(Birthday.friendLine("小明", "12-29", today))
        assertNull(Birthday.friendLine("小明", null, today))
    }

    @Test
    fun birthdayInteraction_suggestedOnlyOnTheDay() {
        val today = day(2026, 12, 21)
        val s = FriendStatus("u", "A", "KAKA", 1, 0, null, null, birthday = "12-21")
        assertTrue(FriendInteraction.BIRTHDAY in FriendInteraction.suggestedFor(s, today))
        assertFalse(FriendInteraction.BIRTHDAY in FriendInteraction.suggestedFor(s.copy(birthday = "12-22"), today))
    }

    @Test
    fun feed_highlightsBirthday() {
        val today = day(2026, 12, 21)
        val s = FriendStatus("u", "A", "KAKA", 1, 0, null, null, birthday = "12-21")
        val first = FriendFeed.today(listOf(s), today).first()
        assertEquals("今天生日 🎂 去說聲生日快樂吧", first.text)
        assertTrue(first.highlight)
    }
}
