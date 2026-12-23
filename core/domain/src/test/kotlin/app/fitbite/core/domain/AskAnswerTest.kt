package app.fitbite.core.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AskAnswerTest {
    private val today = 20000L

    @Test fun canAsk() {
        val f = FriendStatus("a", "A", "KAKA", 1, 1, today, null)
        assertTrue(DailyQuestion.canAsk(true, f, today))
        assertFalse(DailyQuestion.canAsk(false, f, today))
        assertFalse(DailyQuestion.canAsk(true, f.copy(paused = true), today))
        assertFalse(DailyQuestion.canAsk(true, f.copy(answer = "麵", answerDay = today), today))
        assertTrue(DailyQuestion.canAsk(true, f.copy(answer = "麵", answerDay = today - 1), today))
    }
}
