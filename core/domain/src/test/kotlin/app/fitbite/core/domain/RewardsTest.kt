package app.fitbite.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test

class RewardsTest {
    private val day = 20_000L
    private fun quests(breakfast: Boolean, meals: Int, water: Boolean) = DailyQuests.of(breakfast, meals, water, false, hasFriends = false)

    @Test
    fun earnsPerQuestAndBonusForAll() {
        val one = Rewards.State(day).settle(day, quests(true, 1, false))
        assertEquals(10, one.points)
        val all = one.settle(day, quests(true, 2, true))
        assertEquals(Rewards.FULL_DAY, all.points)
        assertEquals(Rewards.FULL_DAY, all.earnedOn(day))
    }

    @Test
    fun neverTakesPointsBackOrCountsTwice() {
        val all = Rewards.State(day).settle(day, quests(true, 2, true))
        assertSame(all, all.settle(day, quests(true, 2, true)))
        assertSame(all, all.settle(day, quests(false, 0, false)))
    }

    @Test
    fun oldDaysOnlyCountOnce() {
        val s = Rewards.State(startDay = day, pastDays = 2)
        assertEquals(80, s.points)
        assertSame(s, s.settle(day - 1, quests(true, 3, true)))
    }

    @Test
    fun redeemSpendsAndUndoReturns() {
        val s = Rewards.State(day, pastDays = 3).save(null, "  看一場  電影 ", 100).save(null, "去按摩", 300)
        assertEquals("看一場 電影", s.rewards.first().title)
        assertEquals(1L, s.ready?.id)
        assertSame(s, s.redeem(2, day))
        val used = s.redeem(1, day)
        assertEquals(20, used.points)
        assertNull(used.ready)
        // 之後改獎勵或刪掉，花掉的點數不變。
        assertEquals(20, used.save(1, "看電影", 500).remove(2).points)
        assertEquals(120, used.undoRedeem(used.redeemed.last().id).points)
    }

    @Test
    fun rejectsEmptyReward() {
        val s = Rewards.State(day)
        assertSame(s, s.save(null, "   ", 100))
        assertSame(s, s.save(null, "書", 0))
        assertEquals(Rewards.TITLE_MAX, s.save(null, "字".repeat(50), 100).rewards.single().title.length)
    }

    @Test
    fun estimatesDays() {
        assertEquals(3, Rewards.daysFor(100))
        assertEquals(25, Rewards.daysFor(1_000))
    }
}
