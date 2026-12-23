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

class QuestionAllAnsweredTest {
    @org.junit.Test fun allAnswered() {
        org.junit.Assert.assertEquals("3 位好友都回答了 🎉", DailyQuestion.answeredLine(3, 3, 0))
        org.junit.Assert.assertEquals("3 位好友都回答了 🎉，有 1 位跟你一樣 😆", DailyQuestion.answeredLine(3, 3, 1))
        org.junit.Assert.assertEquals("1/1 位好友回答了", DailyQuestion.answeredLine(1, 1, 0))
    }
}
