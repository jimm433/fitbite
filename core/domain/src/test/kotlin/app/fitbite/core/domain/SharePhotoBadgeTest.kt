package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SharePhotoBadgeTest {
    @Test fun badgesHintMemory() {
        val base = Achievements.Stats(totalEntries = 0, loggedDays = emptySet(), breakfastDays = 0, weighIns = 0)
        assertTrue(Achievements.evaluate(base.copy(photosSent = 5)).first { it.id == "share_photo_5" }.unlocked)
        assertEquals(2, Achievements.evaluate(base.copy(photosReceived = 2)).first { it.id == "share_photo_recv_5" }.current)
        assertEquals("📸 今天有 2 位好友約你分享照片", CareHint.photoLine(2))
        assertNull(CareHint.photoLine(0))
        assertEquals("📨 對方最近約你分享照片 2 次 📸", FriendMemories.photosReceived(listOf(FriendInteraction.SHARE_PHOTO, FriendInteraction.SHARE_PHOTO)))
        assertNull(FriendMemories.photosReceived(listOf(FriendInteraction.SHARE_PHOTO)))
    }
}
