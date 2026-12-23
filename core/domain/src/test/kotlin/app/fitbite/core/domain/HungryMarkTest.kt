package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class HungryMarkTest {
    private val t = 20000L

    @Test fun mark() {
        val f = FriendStatus("a", "A", "KAKA", 1, 1, t, null, mood = "HUNGRY", moodDay = t)
        assertEquals(" 🍚", CareHint.hungryMark(f, t, reminded = false))
        assertEquals("", CareHint.hungryMark(f, t, reminded = true))
        assertEquals("", CareHint.hungryMark(f.copy(moodDay = t - 1), t, reminded = false))
        assertEquals("", CareHint.hungryMark(f.copy(mood = "GREAT"), t, reminded = false))
    }
}
