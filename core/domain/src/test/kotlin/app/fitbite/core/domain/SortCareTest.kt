package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class SortCareTest {
    @Test fun order() {
        val today = 200L
        val tired = FriendStatus("t", "T", "KAKA", 1, 1, today, null, mood = Mood.TIRED.name, moodDay = today)
        val missing = FriendStatus("m", "M", "KAKA", 1, 1, today - 5, null)
        val ok = FriendStatus("a", "A", "KAKA", 1, 1, today, null)
        assertEquals(listOf("t", "m", "a"), FriendSort.CARE.apply(listOf(ok, missing, tired), today).map { it.uid })
    }
}
