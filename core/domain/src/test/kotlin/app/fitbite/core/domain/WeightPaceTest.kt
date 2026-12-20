package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class WeightPaceTest {
    @Test fun tooFewPoints() {
        assertNull(WeightPace.check(listOf(0L to 70.0, 21L to 66.0)))
    }

    @Test fun spanTooShort() {
        assertNull(WeightPace.check(listOf(0L to 70.0, 5L to 69.0, 10L to 67.0)))
    }

    @Test fun healthyPaceIsFine() {
        // 3 週掉 1.5 kg ≈ 每週 0.5 kg（0.7%）
        assertNull(WeightPace.check(listOf(0L to 70.0, 7L to 69.5, 14L to 69.0, 21L to 68.5)))
    }

    @Test fun tooFastIsFlagged() {
        // 2 週掉 3 kg = 每週 1.5 kg（約 2.1%）
        val r = WeightPace.check(listOf(0L to 70.0, 7L to 68.5, 14L to 67.0))
        assertNotNull(r)
        assertEquals(1.5, r!!.kgPerWeek, 0.01)
    }

    @Test fun gainIsNotFlagged() {
        assertNull(WeightPace.check(listOf(0L to 60.0, 7L to 61.0, 14L to 62.0)))
    }

    @Test fun onlyLooksAtLastFourWeeks() {
        // 很久以前掉很快，最近穩定
        assertNull(WeightPace.check(listOf(0L to 80.0, 10L to 74.0, 60L to 70.0, 70L to 70.0, 80L to 69.8)))
    }
}
