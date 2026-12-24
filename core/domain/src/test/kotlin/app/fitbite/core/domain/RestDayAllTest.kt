package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class RestDayAllTest {
    @Test fun sundayElevenAm() {
        val winterSun = LocalDate.of(2027, 1, 10).toEpochDay()
        val springSun = LocalDate.of(2027, 3, 7).toEpochDay()
        assertEquals(FriendInteraction.REST_DAY, FriendInteraction.extraGreetAllOf(11, winterSun))
        assertEquals(FriendInteraction.PICNIC, FriendInteraction.extraGreetAllOf(11, springSun))
        assertEquals("提醒大家今天好好放鬆 🛋️（3 位）", FriendInteraction.extraGreetAllText(FriendInteraction.REST_DAY, 3))
    }
}
