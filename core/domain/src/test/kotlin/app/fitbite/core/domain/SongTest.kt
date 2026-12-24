package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SongTest {
    @Test fun eveningSong() {
        val sat = LocalDate.of(2027, 3, 6).toEpochDay()
        val f = FriendStatus("a", "A", "KAKA", 1, 1, sat, null)
        assertTrue(FriendInteraction.SONG in FriendInteraction.suggestedFor(f, sat, 20))
        assertFalse(FriendInteraction.SONG in FriendInteraction.suggestedFor(f, sat, 12))
        assertEquals("也分享你一首歌 🎵", FriendInteraction.mirrorLabel(FriendInteraction.SONG))
        assertEquals("想聽你今天喜歡的歌 🎵 回一聲吧", FriendFeed.inviteLine(FriendInteraction.SONG))
        assertTrue(FriendFeed.opensChat(FriendInteraction.SONG))
    }
}
