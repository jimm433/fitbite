package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReceivedWeekTest {
    @Test
    fun summarizesTopThree() {
        val types = listOf(
            FriendInteraction.CHEER, FriendInteraction.CHEER, FriendInteraction.HUG,
            FriendInteraction.WATER, FriendInteraction.SNACK, FriendInteraction.THANKS,
        )
        assertEquals("💌 這 7 天收到 5 次好友互動：加油 2、提醒喝水 1、抱抱 1", ReceivedWeek.line(types))
    }

    @Test
    fun nothingReceived() {
        assertNull(ReceivedWeek.line(emptyList()))
        assertNull(ReceivedWeek.line(listOf(FriendInteraction.THANKS)))
    }
}
