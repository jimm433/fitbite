package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DuoAtRiskTest {
    @Test fun line() {
        assertNull(DuoStreak.atRiskLine("阿明", 2))
        assertEquals("阿明 今天記錄了，你也記一下，你們就一起記錄 6 天了 🔥", DuoStreak.atRiskLine("阿明", 5))
    }
}
