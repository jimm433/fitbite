package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class QuestsMarkBothTest {
    private val f = FriendStatus("a", "A", "KAKA", 1, 1, 100L, null, questsDay = 100L)

    @Test fun marks() {
        assertEquals(" ✅", CareHint.questsMark(f, 100))
        assertEquals(" 🤝", CareHint.questsMark(f, 100, meDone = true))
        assertEquals("", CareHint.questsMark(f, 101, meDone = true))
    }
}
