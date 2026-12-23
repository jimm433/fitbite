package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class AnswerMarkTest {
    @Test fun mark() {
        assertEquals(" 💌", CareHint.answerMark(true))
        assertEquals("", CareHint.answerMark(false))
    }
}

class PendingLineTest {
    @Test fun line() {
        assertEquals("💌 還有 2 位好友今天揪你或跟你問候，記得回一聲", CareHint.pendingLine(2))
        org.junit.Assert.assertNull(CareHint.pendingLine(0))
    }
}
