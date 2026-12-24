package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class ClapAllTest {
    @Test fun text() {
        assertEquals("幫完成小任務的好友拍拍手 👏（3 位）", FriendInteraction.extraGreetAllText(FriendInteraction.QUEST_CLAP, 3))
    }
}
