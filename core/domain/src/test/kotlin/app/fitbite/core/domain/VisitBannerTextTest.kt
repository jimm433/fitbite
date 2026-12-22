package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class VisitBannerTextTest {
    @Test fun text() {
        assertEquals("阿明帶著卡卡來找你玩！", VisitBannerText.of(FriendInteraction.VISIT, "阿明", "卡卡", "x"))
        assertEquals("阿明：加油！", VisitBannerText.of(FriendInteraction.CHEER, "阿明", "卡卡", "加油！"))
    }
}
