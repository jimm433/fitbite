package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ChatSameMoodTest {
    @Test fun lines() {
        assertEquals("我今天也${Mood.TIRED.label}，一起撐過去 💪", ChatQuickLines.sameMoodLine(Mood.TIRED, Mood.TIRED))
        assertEquals("我今天也${Mood.GREAT.label} ${Mood.GREAT.emoji}，好巧！", ChatQuickLines.sameMoodLine(Mood.GREAT, Mood.GREAT))
        assertNull(ChatQuickLines.sameMoodLine(Mood.GREAT, Mood.TIRED))
        assertNull(ChatQuickLines.sameMoodLine(null, Mood.TIRED))
    }
}
