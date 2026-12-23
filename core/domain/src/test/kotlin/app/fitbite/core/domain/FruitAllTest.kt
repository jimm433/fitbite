package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FruitAllTest {
    private val saturday = 2L + 7 * 3000

    @Test fun weekendAfternoon_fruitForAll() {
        assertEquals(FriendInteraction.FRUIT, FriendInteraction.greetAllOf(15, saturday))
        assertEquals("🍎 今天有 2 位好友揪你吃水果", CareHint.fruitLine(2))
        assertNull(CareHint.fruitLine(0))
    }
}
