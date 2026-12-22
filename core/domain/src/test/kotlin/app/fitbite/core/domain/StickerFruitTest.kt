package app.fitbite.core.domain

import app.fitbite.core.model.Mascot
import app.fitbite.core.model.MascotAction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StickerFruitTest {
    @Test fun fruitRoundTrip() {
        assertTrue(MascotAction.FRUIT in ChatSticker.choices)
        val s = ChatSticker.parse(ChatSticker.encode(Mascot.KAKA, MascotAction.FRUIT))!!
        assertEquals(MascotAction.FRUIT, s.action)
    }
}
