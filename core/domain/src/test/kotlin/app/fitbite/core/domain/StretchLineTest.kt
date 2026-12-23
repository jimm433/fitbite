package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StretchLineTest {
    @Test fun line() {
        assertEquals("🙆 今天有 2 位好友揪你動一動", CareHint.stretchLine(2))
        assertNull(CareHint.stretchLine(0))
    }
}
