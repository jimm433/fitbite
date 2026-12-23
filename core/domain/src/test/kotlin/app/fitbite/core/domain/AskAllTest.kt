package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class AskAllTest {
    private val today = 20000L

    @Test fun askable() {
        val a = FriendStatus("a", "A", "KAKA", 1, 1, today, null)
        val b = a.copy(uid = "b", answer = "麵", answerDay = today)
        val c = a.copy(uid = "c")
        val d = a.copy(uid = "d", paused = true)
        assertEquals(listOf("a", "c"), DailyQuestion.askable(true, listOf(a, b, c, d), today) { false })
        assertEquals(listOf("c"), DailyQuestion.askable(true, listOf(a, b, c, d), today) { it == "a" })
        assertEquals(emptyList<String>(), DailyQuestion.askable(false, listOf(a, c), today) { false })
    }
}
