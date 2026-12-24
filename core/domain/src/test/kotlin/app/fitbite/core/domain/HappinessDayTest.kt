package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class HappinessDayTest {
    private fun d(y: Int, m: Int, day: Int) = LocalDate.of(y, m, day).toEpochDay()

    @Test fun march20() {
        assertEquals(FriendInteraction.HAPPINESS_DAY, FriendInteraction.holidayOn(d(2027, 3, 20)))
        assertEquals(FriendInteraction.WATER_DAY, FriendInteraction.holidayOn(d(2027, 3, 22)))
        assertEquals("今天國際幸福日，你今天開心的事是什麼？😊", ChatQuickLines.monthLine(d(2027, 3, 20)))
        assertEquals("祝你今天也幸福 😊", FriendInteraction.mirrorLabel(FriendInteraction.HAPPINESS_DAY))
    }
}
