package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class HydrationTest {
    @Test fun scalesWithWeight() = assertEquals(2700, Hydration.goalMl(90.0))
    @Test fun roundsTo50() = assertEquals(1650, Hydration.goalMl(55.0))
    @Test fun hasFloor() = assertEquals(1500, Hydration.goalMl(40.0))
    @Test fun hasCeiling() = assertEquals(4000, Hydration.goalMl(200.0))
}
