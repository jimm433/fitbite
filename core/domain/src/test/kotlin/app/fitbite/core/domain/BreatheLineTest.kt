package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BreatheLineTest {
    @Test fun line() {
        assertEquals("🍃 今天有 1 位好友陪你深呼吸", CareHint.breatheLine(1))
        assertNull(CareHint.breatheLine(0))
    }
}
