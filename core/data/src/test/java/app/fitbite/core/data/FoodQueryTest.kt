package app.fitbite.core.data

import org.junit.Assert.assertEquals
import org.junit.Test

class FoodQueryTest {
    @Test
    fun normalizesFullWidth() {
        assertEquals("台灣ABC 1", FoodQuery.normalize("　台灣ＡＢＣ　１ "))
    }

    @Test
    fun escapesLikeWildcards() {
        assertEquals("50\\%\\_a", FoodQuery.escapeLike("50%_a"))
    }
}
