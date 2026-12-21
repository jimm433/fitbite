package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WeeklyRecapTest {
    @Test
    fun sendsOnceOnSundayEvening() {
        assertTrue(WeeklyRecap.shouldSend(7, 20, 100, null))
        assertTrue(WeeklyRecap.shouldSend(7, 19, 100, 93))
        assertFalse(WeeklyRecap.shouldSend(7, 20, 100, 100))
        assertFalse(WeeklyRecap.shouldSend(7, 18, 100, null))
        assertFalse(WeeklyRecap.shouldSend(6, 21, 100, null))
    }

    @Test
    fun messageIsGentle() {
        assertEquals("這週 7 天全都有記錄，太穩了！ 喝水達標 3 天。 目前連續 12 天。", WeeklyRecap.message(7, 3, 12))
        assertEquals("這週比較忙吧？下週從一餐開始就好。", WeeklyRecap.message(0, 0, 0))
    }
}

class WeeklyRecapSocialTest {
    @org.junit.Test
    fun mentionsCheersOnlyWhenAny() {
        org.junit.Assert.assertTrue(WeeklyRecap.message(5, 0, 0, cheersSent = 4).endsWith("你還給好友送了 4 次鼓勵 💛"))
        org.junit.Assert.assertFalse(WeeklyRecap.message(5, 0, 0).contains("鼓勵"))
    }

    @org.junit.Test
    fun mentionsDuoDays() {
        org.junit.Assert.assertTrue(WeeklyRecap.message(5, 0, 0, duoDays = 3).contains("有 3 天和好友一起記錄"))
        org.junit.Assert.assertFalse(WeeklyRecap.message(5, 0, 0).contains("一起記錄"))
    }
}
