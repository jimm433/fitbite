package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class EatWellLineTest {
    @Test fun line() {
        assertNull(CareHint.eatWellLine(0, Mood.HUNGRY))
        assertEquals("🍙 今天有 2 位好友提醒你好好吃一餐", CareHint.eatWellLine(2, Mood.OK))
        assertEquals("🍙 今天有 1 位好友提醒你好好吃一餐，快去吃吧", CareHint.eatWellLine(1, Mood.HUNGRY))
    }
}
