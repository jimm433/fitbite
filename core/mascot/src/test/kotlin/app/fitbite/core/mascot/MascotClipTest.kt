package app.fitbite.core.mascot

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MascotClipTest {

    @Test
    fun clockShowsEveryFrameOnceInOrder() {
        val clock = ClipClock(List(8) { 25f })
        val seen = (1..60).map { clock.advanceTo(it * 1000.0 / 120) { true } }
        assertEquals((0..7).toList() + (0..7).toList(), seen.filterIndexed { i, v -> i == 0 || seen[i - 1] != v }.take(16))
    }

    @Test
    fun clockWaitsForFramesThatAreNotReady() {
        val clock = ClipClock(List(4) { 25f })
        assertEquals(1, clock.advanceTo(90.0) { it < 2 })
        assertEquals(2, clock.advanceTo(100.0) { true })
    }

    @Test
    fun clockDoesNotFastForwardAfterBackground() {
        val clock = ClipClock(List(4) { 25f })
        assertEquals(1, clock.advanceTo(3_600_000.0) { true })
        assertTrue(clock.untilNextMs in 24.0..26.0)
    }
}
