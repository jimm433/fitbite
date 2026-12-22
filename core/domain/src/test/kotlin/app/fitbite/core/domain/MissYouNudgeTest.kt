package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MissYouNudgeTest {
    private val wednesday = LocalDate.of(2026, 12, 23).toEpochDay()

    @Test fun onlyWednesdayEveningOncePerWeek() {
        assertTrue(MissYouNudge.shouldSend(wednesday, 19, null))
        assertFalse(MissYouNudge.shouldSend(wednesday, 18, null))
        assertFalse(MissYouNudge.shouldSend(wednesday - 1, 20, null))
        assertFalse(MissYouNudge.shouldSend(wednesday, 20, wednesday))
        assertTrue(MissYouNudge.shouldSend(wednesday, 20, wednesday - 7))
    }

    @Test fun messageNamesUpToTwo() {
        assertNull(MissYouNudge.message(emptyList()))
        assertEquals("和 阿明 好一陣子沒互動了，打聲招呼吧 👋", MissYouNudge.message(listOf("阿明")))
        assertEquals("和 A、B 等 3 位好友好一陣子沒互動了，打聲招呼吧 👋", MissYouNudge.message(listOf("A", "B", "C")))
    }
}
