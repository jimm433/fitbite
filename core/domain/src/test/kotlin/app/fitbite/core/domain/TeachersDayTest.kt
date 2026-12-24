package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class TeachersDayTest {
    private fun d(y: Int, m: Int, day: Int) = LocalDate.of(y, m, day).toEpochDay()

    @Test fun sept28() {
        assertEquals(FriendInteraction.TEACHERS_DAY, FriendInteraction.holidayOn(d(2027, 9, 28)))
        assertEquals("📚 明天就是教師節，記得祝福好友", FriendInteraction.holidayEveLine(d(2027, 9, 27)))
        assertEquals("教師節快樂，謝謝你常常分享好方法 📚", ChatQuickLines.monthLine(d(2027, 9, 28)))
        assertEquals("也祝你教師節快樂", FriendInteraction.mirrorLabel(FriendInteraction.TEACHERS_DAY))
    }
}
