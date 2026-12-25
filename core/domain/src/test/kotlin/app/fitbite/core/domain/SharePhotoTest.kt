package app.fitbite.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SharePhotoTest {
    @Test fun weekdayDusk() {
        val sat = LocalDate.of(2027, 3, 6).toEpochDay()
        val wed = LocalDate.of(2027, 3, 10).toEpochDay()
        val f = FriendStatus("a", "A", "KAKA", 1, 1, wed, null)
        assertTrue(FriendInteraction.SHARE_PHOTO in FriendInteraction.suggestedFor(f, wed, 18))
        assertFalse(FriendInteraction.SHARE_PHOTO in FriendInteraction.suggestedFor(f.copy(lastLoggedDay = sat), sat, 18))
        assertFalse(FriendInteraction.SHARE_PHOTO in FriendInteraction.suggestedFor(f, wed, 9))
        assertEquals("我也分享一張 📸", FriendInteraction.mirrorLabel(FriendInteraction.SHARE_PHOTO))
        assertEquals("想看你今天拍的照片 📸 回一聲吧", FriendFeed.inviteLine(FriendInteraction.SHARE_PHOTO))
    }
}
