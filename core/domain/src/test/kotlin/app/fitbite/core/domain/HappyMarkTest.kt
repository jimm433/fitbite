package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class HappyMarkTest {
    private val t = 20000L

    @Test fun mark() {
        val f = FriendStatus("a", "A", "KAKA", 1, 1, t, null, mood = "GREAT", moodDay = t)
        assertEquals(" ✨", CareHint.happyMark(f, t, sent = false))
        assertEquals("", CareHint.happyMark(f, t, sent = true))
        assertEquals("", CareHint.happyMark(f.copy(mood = "OK"), t, sent = false))
    }
}
