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
        for (m in Mascot.entries) assertEquals(4, Battle.fighter(m).moves.size)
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
    fun stagesGrowUntilTheCap() {
        assertTrue(Battle.stageFoe(5).boss)
        assertFalse(Battle.stageFoe(6).boss)
        assertEquals(Battle.stageFoe(101).atk, Battle.stageFoe(199).atk)
        assertTrue(Battle.stageFoe(1).hp < Battle.stageFoe(20).hp)
    }

    /** 和網頁版打同樣的 60 場，結果要一模一樣。場次怎麼打見 web/test/battle.sample.mjs。 */
    @Test
    fun sameResultsAsTheWebVersion() {
        val pets = Mascot.entries
        val items = Battle.Item.entries
        val gear = listOf(null) + Battle.Gear.entries
        val lines = (0 until 60).map { n ->
            val me = Battle.Entrant(pets[n % pets.size], 150 + n * 3, 20 + n / 2)
            var b = Battle.start(me, Battle.stageFoe(n + 1), n * 7919 + 13, gear[n % gear.size])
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
