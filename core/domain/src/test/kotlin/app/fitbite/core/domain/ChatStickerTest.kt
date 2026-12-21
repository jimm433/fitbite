package app.fitbite.core.domain

import app.fitbite.core.model.Mascot
import app.fitbite.core.model.MascotAction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ChatStickerTest {
    @Test
    fun roundTrips() {
        val text = ChatSticker.encode(Mascot.SHIBA, MascotAction.CHEER)
        assertEquals(ChatSticker.Sticker(Mascot.SHIBA, MascotAction.CHEER), ChatSticker.parse(text))
        assertEquals("傳了貼圖：小柴歡呼", ChatSticker.preview(text))
        assertEquals(true, text.length <= 200)
    }

    @Test
    fun plainTextIsNotSticker() {
        assertNull(ChatSticker.parse("哈囉〔貼圖:CHEER:KAKA〕"))
        assertNull(ChatSticker.parse("〔貼圖:DANCE:KAKA〕"))
        assertEquals("早安", ChatSticker.preview("早安"))
    }
}
