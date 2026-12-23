package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class StressedUidsTest {
    @Test fun none() {
        val a = FriendStatus("a", "A", "KAKA", 1, 1, 10L, null)
        assertEquals(emptyList<String>(), CareHint.stressedUids(listOf(a), 10L))
    }
}
