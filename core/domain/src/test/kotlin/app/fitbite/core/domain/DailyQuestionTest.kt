package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DailyQuestionTest {
    private val today = 20_000L

    @Test
    fun rotatesDaily() {
        assertEquals(DailyQuestion.questionOf(today), DailyQuestion.questionOf(today + DailyQuestion.QUESTIONS.size))
        assertNotEquals(DailyQuestion.questionOf(today), DailyQuestion.questionOf(today + 1))
        // 負數日期也不會當掉
        DailyQuestion.questionOf(-1)
    }

    @Test
    fun cleansAnswer() {
        assertEquals("牛肉 麵", DailyQuestion.cleanAnswer(" 牛肉\n麵 "))
        assertEquals(DailyQuestion.ANSWER_MAX, DailyQuestion.cleanAnswer("麵".repeat(80)).length)
    }

    @Test
    fun answerOnlyCountsToday() {
        val s = FriendStatus("a", "阿明", "KAKA", 1, 0, null, null, answer = "牛肉麵", answerDay = today)
        assertEquals("牛肉麵", s.answerOn(today))
        assertNull(s.answerOn(today + 1))
        assertNull(s.copy(paused = true).answerOn(today))
    }
}

class AnswerLikeTest {
    @org.junit.Test
    fun suggestedOnlyWhenAnsweredToday() {
        val today = 20_000L
        val s = FriendStatus("a", "阿明", "KAKA", 1, 0, null, null, answer = "牛肉麵", answerDay = today)
        org.junit.Assert.assertTrue(FriendInteraction.ANSWER_LIKE in FriendInteraction.suggestedFor(s, today))
        org.junit.Assert.assertFalse(FriendInteraction.ANSWER_LIKE in FriendInteraction.suggestedFor(s, today + 1))
    }
}
