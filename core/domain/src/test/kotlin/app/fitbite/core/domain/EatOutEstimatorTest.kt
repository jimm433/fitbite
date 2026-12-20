package app.fitbite.core.domain

import app.fitbite.core.domain.EatOutEstimator.Mode
import app.fitbite.core.domain.EatOutEstimator.SoupBase
import org.junit.Assert.assertEquals
import org.junit.Test

class EatOutEstimatorTest {
    @Test
    fun hotpotUsesSoupBaseForSoupBowls() {
        val counts = mapOf("pork" to 2, "veg" to 1, "soup" to 2)
        assertEquals(600 + 50 + 300, EatOutEstimator.kcal(Mode.HOTPOT, counts, SoupBase.SPICY))
        assertEquals(600 + 50 + 40, EatOutEstimator.kcal(Mode.HOTPOT, counts, SoupBase.CLEAR))
    }

    @Test
    fun buffetSumsPortionsAndIgnoresNegatives() {
        assertEquals(280 + 120, EatOutEstimator.kcal(Mode.BUFFET, mapOf("rice" to 1, "veg" to 2, "fish" to -1)))
    }

    @Test
    fun names() {
        assertEquals("火鍋・麻辣（豬肉片 2 盤、蔬菜 1 盤）", EatOutEstimator.name(Mode.HOTPOT, mapOf("pork" to 2, "veg" to 1), SoupBase.SPICY))
        assertEquals("自助餐", EatOutEstimator.name(Mode.BUFFET, emptyMap()))
        assertEquals("自助餐（炸物 1 份）", EatOutEstimator.name(Mode.BUFFET, mapOf("fried" to 1)))
    }
}
