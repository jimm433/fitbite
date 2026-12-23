package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HappyLineTest {
    @Test fun line() {
        assertNull(CareHint.happyLine(0))
        assertEquals("😄 今天有 2 位好友跟你一起開心", CareHint.happyLine(2))
    }
}
