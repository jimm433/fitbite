package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class YogaDayTest {
    private fun d(y: Int, m: Int, day: Int) = LocalDate.of(y, m, day).toEpochDay()

    @Test fun june21() {
        assertEquals(FriendInteraction.YOGA_DAY, FriendInteraction.holidayOn(d(2027, 6, 21)))
        assertEquals("今天國際瑜伽日，一起伸展一下吧 🧘‍♀️", ChatQuickLines.monthLine(d(2027, 6, 21)))
        assertEquals("一起伸展、深呼吸 🧘‍♀️", FriendInteraction.mirrorLabel(FriendInteraction.YOGA_DAY))
    }
}
