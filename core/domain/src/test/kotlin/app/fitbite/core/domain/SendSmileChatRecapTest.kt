package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SendSmileChatRecapTest {
    @Test fun chatAndRecap() {
        val sat = LocalDate.of(2027, 3, 6).toEpochDay()
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        val line = "早上忙不忙？給你一個微笑 🙂"
        assertTrue(line in ChatQuickLines.forFriend(null, wed, 10))
        assertFalse(line in ChatQuickLines.forFriend(null, sat, 10))
        assertTrue(WeeklyRecap.message(3, 0, 0, smiles = 2).contains("送好友微笑 2 次 🙂"))
        assertFalse(WeeklyRecap.message(3, 0, 0).contains("微笑"))
    }
}
