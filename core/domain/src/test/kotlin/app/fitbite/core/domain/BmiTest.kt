package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class BmiTest {
    @Test
    fun valueAndCategory() {
        assertEquals(22.86, Bmi.value(70.0, 175.0), 0.01)
        assertEquals(Bmi.Category.HEALTHY, Bmi.category(22.86))
        assertEquals(Bmi.Category.UNDER, Bmi.category(18.0))
        assertEquals(Bmi.Category.OVER, Bmi.category(24.0))
        assertEquals(Bmi.Category.OBESE, Bmi.category(27.0))
    }

    @Test
    fun healthyRange() {
        val r = Bmi.healthyRange(160.0)
        assertEquals(47.36, r.start, 0.01)
        assertEquals(61.44, r.endInclusive, 0.01)
    }
}
