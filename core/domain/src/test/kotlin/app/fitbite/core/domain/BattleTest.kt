package app.fitbite.core.domain

import app.fitbite.core.model.Mascot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class BattleTest {
    private fun pet(mascot: Mascot) = Battle.Entrant(mascot, 200, 30)

    @Test
    fun elementsFormARing() {
        assertEquals(5, generateSequence(Battle.Element.FIRE) { it.beats }.take(5).toSet().size)
        for (e in Battle.Element.entries) {
            assertEquals(Battle.STRONG, Battle.matchup(e, e.beats), 0.0)
            assertEquals(Battle.WEAK, Battle.matchup(e.beats, e), 0.0)
        }
        for (m in Mascot.entries) {
            assertEquals(3, Battle.fighter(m).moves.size)
            assertEquals(Battle.Ult.entries.size, Battle.fighter(m).ults.size)
        }
    }

    @Test
    fun movesNeedEnergy() {
        val b = Battle.start(pet(Mascot.KAKA), pet(Mascot.BEAR), 1)
        assertTrue(b.canUse(Battle.ELEMENTAL))
        assertFalse(b.canUse(Battle.ULTIMATE))
        assertEquals(b to emptyList<Battle.Event>(), Battle.takeTurn(b, Battle.ULTIMATE))
    }

    @Test
    fun oneItemPerTurnTwoPerBattle() {
        val first = Battle.useItem(Battle.start(pet(Mascot.KAKA), pet(Mascot.BEAR), 1), Battle.Item.TEA).first
        assertEquals(5, first.me.energy)
        assertFalse(first.canItem)
        val second = Battle.useItem(Battle.takeTurn(first, Battle.BASIC).first, Battle.Item.BUBBLE).first
        assertFalse(Battle.takeTurn(second, Battle.BASIC).first.canItem)
    }

    @Test
    fun stagesGrow() {
        assertTrue(Battle.stageFoe(5).boss)
        assertFalse(Battle.stageFoe(6).boss)
        assertEquals(Battle.Ult.FINAL, Battle.stageFoe(100).ult)
        assertEquals(Battle.Place(4, 9, true), Battle.placeOf(100))
        assertTrue(Battle.stageFoe(1).hp < Battle.stageFoe(20).hp)
    }

    private fun ult(which: Battle.Ult, foe: Battle.Entrant = pet(Mascot.PENGUIN)): Pair<Battle.State, Battle.Move> {
        val start = Battle.start(pet(Mascot.CAT).copy(ult = which), foe, 5)
        val ready = start.copy(me = start.me.copy(energy = 5, hp = 100), foe = start.foe.copy(guard = true, bubble = true))
        val (after, events) = Battle.takeTurn(ready, Battle.ULTIMATE)
        return after to events.first() as Battle.Move
    }

    @Test
    fun pierceIgnoresGuardAndBubble() {
        assertTrue(ult(Battle.Ult.BLAST).second.blocked)
        val hit = ult(Battle.Ult.PIERCE).second
        assertTrue(hit.damage > 60)
        assertTrue(hit.after.foe.guard && hit.after.foe.bubble)
    }

    @Test
    fun finalMoveOnlyOncePerBattle() {
        val (after, hit) = ult(Battle.Ult.FINAL)
        assertEquals("萬雷貓王", hit.name)
        assertEquals(Battle.Ult.BLAST, after.me.ult)
    }

    @Test
    fun drainHealsHalfTheDamage() {
        val start = Battle.start(pet(Mascot.CAT).copy(ult = Battle.Ult.DRAIN), Battle.Entrant(Mascot.PENGUIN, 900, 1), 5)
        val hit = Battle.takeTurn(start.copy(me = start.me.copy(energy = 4, hp = 50)), Battle.ULTIMATE).second.first() as Battle.Move
        assertEquals(hit.damage / 2, hit.heal)
        assertEquals(50 + hit.heal, hit.after.me.hp)
    }

    @Test
    fun stageRules() {
        fun at(rule: Battle.Rule?, turn: Int = 1) =
            Battle.start(Battle.Entrant(Mascot.KAKA, 900, 10), Battle.Entrant(Mascot.BEAR, 900, 1), 1, null, rule).copy(turn = turn)
        fun after(rule: Battle.Rule?, turn: Int = 1) = Battle.takeTurn(at(rule, turn), Battle.BASIC).first
        assertEquals(0, at(Battle.Rule.DRY).me.energy)
        assertEquals(Battle.ULTIMATE, at(Battle.Rule.CHARGED).next)
        assertFalse(at(Battle.Rule.NO_ITEM).canItem)
        assertEquals(false, after(Battle.Rule.LIMIT, 10).won)
        assertEquals(null, after(Battle.Rule.LIMIT, 9).won)
        assertTrue(after(Battle.Rule.SHIELD, 2).foe.guard)
        assertTrue(after(Battle.Rule.REGEN).foe.hp > after(null).foe.hp)
    }

    /** 和網頁版打同樣的 60 場，結果要一模一樣。場次怎麼打見 web/test/battle.sample.mjs。 */
    @Test
    fun sameResultsAsTheWebVersion() {
        val pets = Mascot.entries
        val items = Battle.Item.entries
        val gear = listOf(null) + Battle.Gear.entries
        val lines = (0 until 60).map { n ->
            val me = Battle.Entrant(pets[n % pets.size], 150 + n * 3, 20 + n / 2, ult = Battle.Ult.entries[n / 9 % 4])
            var b = Battle.start(me, Battle.stageFoe(n + 1).copy(ult = Battle.Ult.entries[n % 4]), n * 7919 + 13, gear[n % gear.size], Battle.stageRule(n + 1))
            while (b.won == null && b.turn <= 40) {
                if (b.turn % 3 == 2 && b.canItem) b = Battle.useItem(b, items[(n + b.turn) % items.size]).first
                val pick = listOf(3, 1, 2, 0).drop((n + b.turn) % 3).first { b.canUse(it) }
                b = Battle.takeTurn(b, pick).first
            }
            val over = when (b.won) {
                true -> "win"
                false -> "lose"
                null -> ""
            }
            "$n ${b.turn} $over ${b.me.hp} ${b.foe.hp} ${b.seed}"
        }
        assertEquals(File("../../web/test/battle.sample.txt").readText().trim(), lines.joinToString("\n"))
    }
}
