package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SongBadgeTest {
    @Test fun badgesAndLines() {
        val stats = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0,
            songsSent = 5, songsReceived = 2)
        val badges = Achievements.evaluate(stats)
        assertTrue(badges.first { it.id == "song_5" }.unlocked)
        assertEquals(2, badges.first { it.id == "song_recv_5" }.current)
        assertEquals("🎵 今天有 2 位好友想聽你分享一首歌", CareHint.songLine(2))
        assertNull(CareHint.songLine(0))
        assertEquals("📨 對方最近邀你分享歌 2 次 🎵",
            FriendMemories.songsReceived(List(2) { FriendInteraction.SONG }))
    }
}
