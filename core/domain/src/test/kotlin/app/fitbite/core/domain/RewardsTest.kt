package app.fitbite.core.domain

import app.fitbite.core.model.Coat
import app.fitbite.core.model.Mascot
import app.fitbite.core.model.Outfit
import app.fitbite.core.model.Rarity
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class RewardsTest {
    private val day = 20_000L
    private fun quests(breakfast: Boolean, meals: Int, water: Boolean) = DailyQuests.of(breakfast, meals, water, false, hasFriends = false)
    private val full = quests(true, 2, true)

    @Test
    fun earnsPerQuestAndBonusForAll() {
        val one = Rewards.State(day).settle(day, quests(true, 1, false))
        assertEquals(10, one.points)
        val all = one.settle(day, full)
        assertEquals(Rewards.FULL_DAY, all.points)
        assertEquals(Rewards.FULL_DAY, all.earnedOn(day))
    }

    @Test
    fun neverTakesPointsBackOrCountsTwice() {
        val all = Rewards.State(day).settle(day, full)
        assertSame(all, all.settle(day, full))
        assertSame(all, all.settle(day, quests(false, 0, false)))
    }

    @Test
    fun oldDaysOnlyCountOnce() {
        val s = Rewards.State(startDay = day, pastDays = 2)
        assertEquals(80, s.points)
        assertSame(s, s.settle(day - 1, quests(true, 3, true)))
    }

    @Test
    fun itemsCostPointsAndHaveALimit() {
        val s = Rewards.State(day, pastDays = 10)
        val one = s.buy(Battle.Item.ORANGE)
        assertEquals(370, one.points)
        assertEquals(0, one.spend(Battle.Item.ORANGE).items[Battle.Item.ORANGE])
        assertSame(one, one.spend(Battle.Item.TEA))
        assertEquals(Rewards.BAG_MAX, (1..20).fold(s) { x, _ -> x.buy(Battle.Item.ORANGE) }.items[Battle.Item.ORANGE])
    }

    @Test
    fun gearIsBoughtOnceAndWorn() {
        val s = Rewards.State(day, pastDays = 10).buy(Battle.Gear.CLIP)
        assertEquals(Battle.Gear.CLIP, s.worn)
        assertEquals(100, s.points)
        assertSame(s, s.buy(Battle.Gear.CLIP))
        assertSame(s, s.buy(Battle.Gear.BELL))
        assertSame(s, s.wear(Battle.Gear.BELL))
        assertNull(s.wear(null).worn)
    }

    @Test
    fun starsAddUpAndPointsComeOnce() {
        val all = listOf(true, true, true)
        var s = Rewards.State(day).clearStage(1, listOf(true, true, false))
        assertEquals(listOf(1, 5, 2), listOf(s.stage, s.points, s.starCount))
        s = s.clearStage(1, listOf(true, false, true))
        assertEquals(listOf(1, 5, 3), listOf(s.stage, s.points, s.starCount))
        assertSame(s, s.clearStage(3, all))
        assertSame(s, s.clearStage(2, listOf(false, false, false)))
        s = s.clearStage(2, all).clearStage(3, all).clearStage(4, all)
        // 第 5 關是關主。
        assertEquals(s.points + 20, s.clearStage(5, listOf(true, false, false)).points)
        // 星星夠了，等級不到也學得會。
        assertEquals(12, s.starCount)
        assertEquals(Battle.Ult.DRAIN, s.equip(Mascot.CAT, Battle.Ult.DRAIN).ultOf(Mascot.CAT, 1))
        assertEquals(Battle.Ult.BLAST, s.equip(Mascot.CAT, Battle.Ult.PIERCE).ultOf(Mascot.CAT, 1))
    }

    @Test
    fun habitsMakePetsStronger() {
        assertEquals(Battle.Stats(159, 21), Rewards.State(day, pastDays = 2).settle(day, full).stats)
    }

    @Test
    fun eggWaitsInTheMailbox() {
        val s = Rewards.State(day)
        assertEquals(1, s.newMail(emptyList(), day))
        assertTrue(s.eggs.isEmpty())
        val got = s.claim(Rewards.Mail.MOCHI_EGG)
        assertEquals(0, got.newMail(emptyList(), day))
        assertEquals(setOf(Mascot.MOCHI), got.eggs)
        assertSame(got, got.claim(Rewards.Mail.MOCHI_EGG))
        val out = got.hatch(Mascot.MOCHI)
        assertTrue(out.eggs.isEmpty())
        assertTrue(Mascot.MOCHI in out.pets)
        assertSame(out, out.hatch(Mascot.MOCHI))
    }

    @Test
    fun eventGivesAnEggToKeep() {
        val event = PetEvent("mochi1", Mascot.MOCHI, "", "", start = day, end = day + 13, tasks = 6)
        val events = listOf(event)
        val new = Rewards.State(day)
        assertEquals(2, new.newMail(events, day))
        assertEquals(1, new.see(events, day).newMail(events, day))
        assertEquals(1, new.newMail(events, day - 1))
        assertFalse(event.shown(new, day + 14))
        // 全部完成的加分不算一件；活動前後做的不算。
        val some = new.settle(day, full).settle(day + 14, full)
        assertEquals(full.size, event.progress(some))
        assertSame(some, some.claim(event))
        val done = some.settle(day + 13, full)
        assertEquals(6, event.progress(done))
        // 做滿了，結束以後還是可以領，只能領一次。
        assertTrue(event.shown(done, day + 40))
        val egg = done.claim(event)
        assertEquals(setOf(Mascot.MOCHI), egg.eggs)
        assertSame(egg, egg.claim(event))
        val out = egg.hatch(Mascot.MOCHI)
        // 已經有牠了：改送驚喜蛋；全部都有了就送點數。
        val again = event.copy(id = "mochi2")
        assertEquals(setOf(Mascot.CAT), out.claim(again, setOf(Mascot.CAT)).eggs)
        assertEquals(out.points + Rewards.EGG_PRICE, out.claim(again, setOf(Mascot.MOCHI)).points)
    }

    @Test
    fun surpriseEggsNeverRepeat() {
        val pool = setOf(Mascot.CAT, Mascot.BEAR, Mascot.MOCHI)
        val s = Rewards.State(day, pastDays = 30) // 1200 點，夠換四顆
        assertEquals(mapOf(Rarity.COMMON to 55 * 100.0 / 85, Rarity.RARE to 30 * 100.0 / 85), s.eggOdds(pool))
        val all = (1..5).fold(s) { x, i -> x.buyEgg(pool, Random(i)) }
        assertEquals(pool, all.eggs)
        assertEquals(1200 - 3 * Rewards.EGG_PRICE, all.points)
        assertTrue(all.eggOdds(pool).isEmpty())
        val poor = Rewards.State(day, pastDays = 7)
        assertSame(poor, poor.buyEgg(pool))
        // 抽到稀有的比例和寫的一樣。
        val luck = Random(7)
        val rare = (1..20_000).count { Mascot.MOCHI in s.buyEgg(pool, luck).eggs }
        assertEquals(30 / 85.0, rare / 20_000.0, 0.02)
    }

    @Test
    fun coatsNeverRepeat() {
        val s = Rewards.State(day, pastDays = 21) // 840 點，夠抽四次
        val all = (1..6).fold(s) { x, i -> x.draw(Random(i)) }
        assertEquals(Coat.entries.toSet(), all.coats)
        assertEquals(40, all.points)
        val poor = Rewards.State(day, pastDays = 4)
        assertSame(poor, poor.draw())
        val rich = all.copy(pastDays = 100)
        assertSame(rich, rich.draw())
    }

    @Test
    fun eventBossPaysOnce() {
        val event = PetEvent("boss1", Mascot.BEAR, "", "", start = day, end = day + 6, kind = PetEvent.Kind.BOSS, hat = Outfit.Hat.HORNS)
        val s = Rewards.State(day)
        assertTrue(event.fresh(s, day))
        assertFalse(event.canClaim(s))
        val won = s.beat(event)
        assertEquals(Rewards.EVENT_POINTS, won.points)
        assertEquals(won, won.beat(event))
        assertEquals(setOf(Outfit.Hat.HORNS), won.hats)
        // 還沒有帽子時打贏過的，再打贏一次就補上，點數不會多給。
        val later = s.beat(event.copy(hat = null)).beat(event)
        assertEquals(won, later)
        // 手機通知：看過信箱、拿過獎勵或還沒開始都不跳。
        assertTrue(event.worthTelling(s, day))
        assertFalse(event.worthTelling(s, day - 1))
        assertFalse(event.worthTelling(s.see(listOf(event), day), day))
        assertFalse(event.worthTelling(won, day))
        assertFalse(event.fresh(won, day))
        assertTrue(event.shown(won, day + 40))
        assertEquals(Battle.eventFoe(Mascot.BEAR, 0), Battle.eventFoe(Mascot.BEAR, 5))
    }

    @Test
    fun doubledDaysStayDoubled() {
        val event = PetEvent("twice1", Mascot.KAKA, "", "", start = day, end = day + 1, kind = PetEvent.Kind.DOUBLE)
        val full = DailyQuests.of(loggedBreakfast = true, loggedMeals = 2, waterDone = true, sentFriendInteraction = false, hasFriends = false)
        val s = Rewards.State(day).settle(day + 1, full).settle(day + 2, full)
        val more = s.double(listOf(event), day + 5)
        assertEquals(Rewards.FULL_DAY * 2, more.earnedOn(day + 1))
        assertEquals(Rewards.FULL_DAY, more.earnedOn(day + 2))
        assertEquals(s.points + Rewards.FULL_DAY, more.points)
        assertSame(more, more.double(emptyList(), day + 6))
        assertEquals(setOf(day), Rewards.State(day).double(listOf(event), day).doubled)
    }

    @Test
    fun mochiComesFromTheEgg() {
        val s = Rewards.State(day, fighter = Mascot.MOCHI)
        assertFalse(Mascot.MOCHI in s.pets)
        assertEquals(Mascot.CAT, s.fighterOr(Mascot.CAT))
        assertEquals(Mascot.MOCHI, s.copy(hatched = setOf(Mascot.MOCHI)).fighterOr(Mascot.CAT))
    }

    @Test
    fun ultNeedsTheLevel() {
        val s = Rewards.State(day).equip(Mascot.CAT, Battle.Ult.FINAL)
        assertEquals(Battle.Ult.BLAST, s.ultOf(Mascot.CAT, 5))
        assertEquals(Battle.Ult.FINAL, s.ultOf(Mascot.CAT, 6))
        assertEquals(Battle.Ult.BLAST, s.ultOf(Mascot.BEAR, 10))
    }

    @Test
    fun teamsPayOnceAndKeepThreePets() {
        val s = Rewards.State(startDay = 0)
        assertEquals(Battle.TEAM_POINTS, s.clearTeam(1).clearTeam(1).points)
        assertEquals(s, s.clearTeam(2))
        val team = s.teamOr(Mascot.CAT)
        assertEquals(listOf(Mascot.CAT, Mascot.KAKA), team.take(2))
        // 選到已經在隊裡的就對調；糯糯沒孵出來不能上場。
        assertEquals(listOf(Mascot.KAKA, Mascot.CAT), s.putInTeam(Mascot.CAT, 0, Mascot.KAKA).team.take(2))
        assertEquals(3, s.copy(team = listOf(Mascot.MOCHI)).teamOr(Mascot.CAT).size)
        assertEquals(Mascot.CAT, s.copy(team = listOf(Mascot.MOCHI)).teamOr(Mascot.CAT)[0])
    }
}
