package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class QuestionAnsweredTest {
    @Test fun lines() {
        assertNull(DailyQuestion.answeredLine(0, 3, 0))
        assertEquals("2/5 位好友回答了", DailyQuestion.answeredLine(2, 5, 0))
        assertEquals("2/5 位好友回答了，有 1 位跟你一樣 😆", DailyQuestion.answeredLine(2, 5, 1))
    }
}
