package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VeggieChatLineTest {
    @Test fun weekendEvening() {
        val sat = LocalDate.of(2027, 3, 6).toEpochDay()
        val mon = LocalDate.of(2027, 3, 8).toEpochDay()
        assertTrue("晚餐一起多吃一份青菜吧 🥦" in ChatQuickLines.forFriend(null, sat, 18))
        assertFalse("晚餐一起多吃一份青菜吧 🥦" in ChatQuickLines.forFriend(null, mon, 18))
    }
}
