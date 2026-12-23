package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class SortAnswerTest {
    private val today = 20000L

    @Test fun answeredFirst() {
        val base = FriendStatus("a", "A", "KAKA", 1, 1, today, null)
        val a = base
        val b = base.copy(uid = "b", name = "B", answer = "麵", answerDay = today)
        val c = base.copy(uid = "c", name = "C", paused = true, answer = "飯", answerDay = today)
        assertEquals(listOf("b", "a", "c"), FriendSort.ANSWER.apply(listOf(a, b, c), today).map { it.uid })
    }
}
