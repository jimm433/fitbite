package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BrunchChatTest {
    @Test fun weekendMorning() {
        val sat = LocalDate.of(2027, 3, 6).toEpochDay()
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        assertTrue("週末早上好，早午餐吃什麼？🥞" in ChatQuickLines.forFriend(null, sat, 10))
        assertFalse("週末早上好，早午餐吃什麼？🥞" in ChatQuickLines.forFriend(null, wed, 10))
    }
}
