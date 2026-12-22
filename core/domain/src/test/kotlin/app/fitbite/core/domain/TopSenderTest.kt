package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TopSenderTest {
    @Test fun picks_most_frequent_with_three_or_more() {
        assertEquals("💛 這 7 天最常關心你：阿明（3 次）", ReceivedWeek.topSender(listOf("阿明", "小美", "阿明", "阿明")))
        assertNull(ReceivedWeek.topSender(listOf("阿明", "阿明", "小美")))
    }

    @Test fun ties_show_two() {
        assertEquals("💛 這 7 天最常關心你：小美、阿明（3 次）", ReceivedWeek.topSender(List(3) { "阿明" } + List(3) { "小美" }))
    }
}
