package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TopMutualTest {
    @Test fun picksMost() {
        assertEquals("💞 這 7 天你和 B 最常互相關心（5 天）", MutualCare.topFriendLine(listOf("A" to 3, "B" to 5, "C" to 1)))
        assertNull(MutualCare.topFriendLine(listOf("A" to 2)))
    }
}
