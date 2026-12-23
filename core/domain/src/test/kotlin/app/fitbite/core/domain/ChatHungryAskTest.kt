package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ChatHungryAskTest {
    @Test fun hungry() {
        assertEquals("我好餓，有推薦吃什麼嗎？🍽️", ChatQuickLines.askCheerLine(Mood.HUNGRY, Mood.OK))
        assertEquals("我好餓，有推薦吃什麼嗎？🍽️", ChatQuickLines.askCheerLine(Mood.HUNGRY, null))
        assertNull(ChatQuickLines.askCheerLine(Mood.HUNGRY, Mood.HUNGRY))
    }
}
