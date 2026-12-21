package app.fitbite.core.domain

import app.fitbite.core.model.MascotAction
import org.junit.Assert.assertEquals
import org.junit.Test

class FriendPetActionTest {
    private val today = 20_000L
    private val base = FriendStatus("a", "阿明", "KAKA", 1, 2, null, null)

    @Test
    fun picksActionFromStatus() {
        assertEquals(MascotAction.WAVE, FriendPetAction.of(base, today, 12))
        assertEquals(MascotAction.SLEEP, FriendPetAction.of(base, today, 23))
        assertEquals(MascotAction.SLEEP, FriendPetAction.of(base.copy(paused = true, lastLoggedDay = today), today, 12))
        assertEquals(MascotAction.CHEER, FriendPetAction.of(base.copy(lastLoggedDay = today), today, 12))
        assertEquals(MascotAction.WATER, FriendPetAction.of(base.copy(waterDoneDay = today), today, 12))
        assertEquals(MascotAction.MEAL, FriendPetAction.of(base.copy(lastLoggedDay = today, meals = listOf("麵"), mealsDay = today), today, 12))
        assertEquals(MascotAction.REWARD, FriendPetAction.of(base.copy(lastLoggedDay = today, streak = 7), today, 12))
    }
}
