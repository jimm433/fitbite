package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AnimalTalkBadgeTest {
    @Test fun badgesHintMemory() {
        val base = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0)
        assertTrue(Achievements.evaluate(base.copy(animalTalksSent = 5)).first { it.id == "animal_talk_5" }.unlocked)
        assertEquals(2, Achievements.evaluate(base.copy(animalTalksReceived = 2)).first { it.id == "animal_talk_recv_5" }.current)
        assertEquals("🐨 今天有 2 位好友跟你聊喜歡的動物", CareHint.animalTalkLine(2))
        assertNull(CareHint.animalTalkLine(0))
        assertEquals("📨 對方最近跟你聊動物 2 次 🐨", FriendMemories.animalTalksReceived(listOf(FriendInteraction.ANIMAL_TALK, FriendInteraction.ANIMAL_TALK)))
        assertNull(FriendMemories.animalTalksReceived(listOf(FriendInteraction.ANIMAL_TALK)))
    }
}
