package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MutualBestTest {
    @Test fun bestLine() {
        assertEquals("🏆 你們最長連續互相關心 5 天", MutualCare.bestLine(5, 2))
        assertNull(MutualCare.bestLine(5, 5))
        assertNull(MutualCare.bestLine(2, 0))
    }
}
