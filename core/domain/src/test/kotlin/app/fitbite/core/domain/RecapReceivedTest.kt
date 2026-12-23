package app.fitbite.core.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RecapReceivedTest {
    @Test fun mentionsReceived() {
        assertTrue(WeeklyRecap.message(3, 0, 0, received = 6).contains("好友這週送了你 6 次關心 💌"))
        assertFalse(WeeklyRecap.message(3, 0, 0).contains("送了你"))
    }

    @Test fun mentionsAnswers() {
        assertTrue(WeeklyRecap.message(3, 0, 0, answerDays = 4).contains("回答了 4 天今日一問 💭"))
        assertFalse(WeeklyRecap.message(3, 0, 0, answerDays = 2).contains("今日一問"))
    }
}
