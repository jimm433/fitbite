package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KindActChatRecapTest {
    @Test fun chatAndRecap() {
        val sat = LocalDate.of(2027, 3, 13).toEpochDay()
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        val line = "今天想做一件什麼小小的好事呢？💝"
        assertTrue(line in ChatQuickLines.forFriend(null, sat, 11))
        assertFalse(line in ChatQuickLines.forFriend(null, wed, 11))
        assertTrue(WeeklyRecap.message(3, 0, 0, kindActs = 2).contains("約好友做小善事 2 次 💝"))
        assertFalse(WeeklyRecap.message(3, 0, 0).contains("小善事"))
    }
}
