package app.fitbite.core.domain

import app.fitbite.core.model.MascotAction
import org.junit.Assert.assertEquals
import org.junit.Test

class MascotMoodTest {
    @Test fun lateNightSleeps() = assertEquals(MascotAction.SLEEP, MascotMood.pick(23, 0, 1500).action)
    @Test fun earlyMorningSleeps() = assertEquals(MascotAction.SLEEP, MascotMood.pick(3, 900, 1500).action)
    @Test fun overTargetWalks() = assertEquals(MascotAction.WALK, MascotMood.pick(20, 1700, 1500).action)
    @Test fun nearTargetCheers() = assertEquals(MascotAction.CHEER, MascotMood.pick(15, 1300, 1500).action)
    @Test fun lunchTimeEats() = assertEquals(MascotAction.MEAL, MascotMood.pick(12, 0, 1500).action)
    @Test fun afternoonDrinks() = assertEquals(MascotAction.WATER, MascotMood.pick(15, 300, 1500).action)
    @Test fun morningWaves() = assertEquals(MascotAction.WAVE, MascotMood.pick(7, 0, 1500).action)
    @Test fun zeroTargetDoesNotCrash() = assertEquals(MascotAction.MEAL, MascotMood.pick(12, 0, 0).action)
    @Test fun slightlyOverStillCheers() = assertEquals(MascotAction.CHEER, MascotMood.pick(20, 1550, 1500).action)
    @Test fun eveningLowIntakeEncouragesEating() =
        assertEquals(MascotAction.MEAL, MascotMood.pick(21, 500, 1500).action)
    @Test fun eveningNothingLoggedAsksToLog() =
        assertEquals("今天還沒有紀錄，吃過的話補記一下就好。", MascotMood.pick(21, 0, 1500).message)
}
