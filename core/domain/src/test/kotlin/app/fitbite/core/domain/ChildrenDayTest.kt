package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class ChildrenDayTest {
    private fun d(y: Int, m: Int, day: Int) = LocalDate.of(y, m, day).toEpochDay()

    @Test fun april4() {
        assertEquals(FriendInteraction.CHILDREN_DAY, FriendInteraction.holidayOn(d(2027, 4, 4)))
        assertEquals("🎈 明天就是兒童節，記得祝福好友", FriendInteraction.holidayEveLine(d(2027, 4, 3)))
        assertEquals("兒童節快樂，今天也要開開心心的 🎈", ChatQuickLines.monthLine(d(2027, 4, 4)))
        assertEquals("也祝你兒童節快樂", FriendInteraction.mirrorLabel(FriendInteraction.CHILDREN_DAY))
    }
}
