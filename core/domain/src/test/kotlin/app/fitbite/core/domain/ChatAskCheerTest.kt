package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatAskCheerTest {
    @Test fun askWhenTired() {
        assertEquals("我今天有點累，幫我打打氣 🥺", ChatQuickLines.askCheerLine(Mood.TIRED, null))
        assertEquals("我今天壓力有點大，陪我聊聊 🥺", ChatQuickLines.askCheerLine(Mood.STRESSED, Mood.GREAT))
    }

    @Test fun silentOtherwise() {
        assertNull(ChatQuickLines.askCheerLine(Mood.TIRED, Mood.TIRED))
        assertNull(ChatQuickLines.askCheerLine(Mood.GREAT, null))
        assertNull(ChatQuickLines.askCheerLine(null, null))
    }

    @Test fun inQuickLines() {
        assertTrue("我今天有點累，幫我打打氣 🥺" in ChatQuickLines.forFriend(null, 20000, 15, myMood = Mood.TIRED))
    }
}
