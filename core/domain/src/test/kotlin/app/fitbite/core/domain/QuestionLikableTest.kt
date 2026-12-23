package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class QuestionLikableTest {
    @Test fun likable() {
        val t = 20000L
        val a = FriendStatus("a", "A", "KAKA", 1, 0, null, null, answer = "麵", answerDay = t)
        val b = FriendStatus("b", "B", "KAKA", 1, 0, null, null, answer = "飯", answerDay = t)
        val c = FriendStatus("c", "C", "KAKA", 1, 0, null, null)
        assertEquals(listOf("b"), DailyQuestion.likable(listOf(a, b, c), t) { it == "a" })
    }
}
