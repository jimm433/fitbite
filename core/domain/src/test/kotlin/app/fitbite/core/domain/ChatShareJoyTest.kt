package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ChatShareJoyTest {
    @Test fun joy() {
        assertEquals("我今天心情超好，分享給你 😄", ChatQuickLines.askCheerLine(Mood.GREAT, null))
        assertEquals("分你一點我的好心情，打起精神 ✨", ChatQuickLines.askCheerLine(Mood.GREAT, Mood.TIRED))
        assertNull(ChatQuickLines.askCheerLine(Mood.GREAT, Mood.GREAT))
    }
}
