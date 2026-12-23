package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class AnswerMarkTest {
    @Test fun mark() {
        assertEquals(" 💌", CareHint.answerMark(true))
        assertEquals("", CareHint.answerMark(false))
    }
}
