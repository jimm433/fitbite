package app.fitbite.core.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RecapSameAnswerTest {
    @Test fun sameAnswers() {
        assertTrue(WeeklyRecap.message(3, 0, 0, sameAnswers = 2).contains("有 2 次跟好友回答一樣，心有靈犀 ✨"))
        assertFalse(WeeklyRecap.message(3, 0, 0).contains("心有靈犀"))
    }
}
