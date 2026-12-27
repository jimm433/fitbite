package app.fitbite.core.domain

import app.fitbite.core.model.Mascot
import kotlin.math.floor

/**
 * 寵物對戰的規則：屬性、技能、道具與傷害。和網頁版的 battle.js 一致，兩邊要一起改。
 * 只算數字，不碰畫面；同樣的種子和選擇一定打出同樣的結果。
 */
object Battle {
    /** 屬性一個剋下一個：火→草→土→雷→水→火。 */
    enum class Element(val nameZh: String) {
        FIRE("火"), GRASS("草"), EARTH("土"), BOLT("雷"), WATER("水");

        val beats: Element get() = entries[(ordinal + 1) % entries.size]
    }

    const val STRONG = 1.4
    const val WEAK = 0.75

    fun matchup(attack: Element, defend: Element): Double = when {
        attack.beats == defend -> STRONG
        defend.beats == attack -> WEAK
        else -> 1.0
    }

    /** 輔助技能。 */
    enum class Trait(val cost: Int, val short: String, val text: String) {
        GUARD(1, "擋住傷害", "下一次受到的傷害少 65%"),
        HEAL(2, "回復體力", "回復 28% 體力"),
        FOCUS(1, "攻擊提升", "3 回合內攻擊多 40%"),
        NUMB(1, "對手變弱", "小小打一下，對手 2 回合內攻擊少 35%"),
    }

    /** [moves] 依序是普通、屬性、輔助、絕招。 */
    class Fighter(val element: Element, val trait: Trait, val moves: List<String>)

    fun fighter(pet: Mascot): Fighter = checkNotNull(FIGHTERS[pet])

    private val FIGHTERS = mapOf(
        Mascot.KAKA to Fighter(Element.WATER, Trait.HEAL, listOf("肚肚撞", "溫泉水柱", "泡湯休息", "大湧泉")),
        Mascot.CAT to Fighter(Element.BOLT, Trait.NUMB, listOf("貓貓拳", "靜電毛毛", "呼嚕電波", "九命閃電")),
        Mascot.SHIBA to Fighter(Element.FIRE, Trait.FOCUS, listOf("頭槌", "熱血衝刺", "搖尾打氣", "烈焰柴柴")),
        Mascot.PENGUIN to Fighter(Element.WATER, Trait.GUARD, listOf("滑冰撞", "冰水噴射", "冰磚牆", "南極大浪")),
        Mascot.BUNNY to Fighter(Element.GRASS, Trait.HEAL, listOf("兔子踢", "蘿蔔飛彈", "啃啃青草", "月光花海")),
        Mascot.BEAR to Fighter(Element.EARTH, Trait.GUARD, listOf("熊抱", "落石滾滾", "蜂蜜護甲", "大地震")),
        Mascot.FOX to Fighter(Element.FIRE, Trait.NUMB, listOf("尾巴掃", "狐火", "迷惑眨眼", "千狐火雨")),
        Mascot.PANDA to Fighter(Element.GRASS, Trait.FOCUS, listOf("翻滾", "竹葉飛刀", "竹林冥想", "萬竹齊發")),
        Mascot.MOCHI to Fighter(Element.BOLT, Trait.GUARD, listOf("黏黏彈", "麻麻電", "軟Q防護", "雷神大麻薯")),
    )

    const val MAX_ENERGY = 5
    const val BASIC = 0
    const val ELEMENTAL = 1
    const val HELP = 2
    const val ULTIMATE = 3

    fun cost(pet: Mascot, move: Int): Int = when (move) {
        BASIC -> 0
        ELEMENTAL -> 2
        HELP -> fighter(pet).trait.cost
        else -> MAX_ENERGY
    }

    private val POWER = doubleArrayOf(1.0, 1.8, 0.5, 3.4)

    /** 對戰中用的道具，每回合可以用一個，用了還能出招。 */
    enum class Item(val nameZh: String, val price: Int, val short: String, val text: String) {
        ORANGE("元氣橘子", 30, "回復體力", "回復 40% 體力"),
        TEA("能量茶", 40, "能量加 3", "能量加 3 格"),
        CHILI("辣椒醬", 40, "攻擊提升", "3 回合內攻擊多 40%"),
        BUBBLE("泡泡盾", 50, "擋下一招", "完全擋下一次攻擊"),
    }

    const val ITEMS_PER_BATTLE = 2

    /** 買一次就一直有的裝備，一次戴一件。 */
    enum class Gear(val nameZh: String, val price: Int, val text: String) {
        BRACELET("暖暖手環", 300, "體力多 15%"),
        CLIP("尖尖髮夾", 300, "攻擊多 10%"),
        BELL("閃電鈴鐺", 400, "開場多 2 格能量"),
        CLOVER("四葉草", 500, "每回合回復 3% 體力"),
    }

    const val STAGE_CAP = 100
    private const val BOSS_EVERY = 5
    private val FOES = listOf(
        Mascot.BUNNY, Mascot.SHIBA, Mascot.PENGUIN, Mascot.CAT, Mascot.BEAR, Mascot.FOX, Mascot.PANDA, Mascot.KAKA,
    )

    fun isBoss(stage: Int): Boolean = stage % BOSS_EVERY == 0
    fun winPoints(stage: Int): Int = if (isBoss(stage)) 20 else 5

    /** 上場的一隻：角色、體力、攻擊。 */
    data class Entrant(val pet: Mascot, val hp: Int, val atk: Int, val boss: Boolean = false)

    data class Stats(val hp: Int, val atk: Int)

    /** 體力看喝水達標的天數，攻擊看記錄三餐的小任務次數。 */
    fun myStats(waterDays: Int, mealQuests: Int) = Stats(150 + 3 * minOf(waterDays, 100), 20 + minOf(mealQuests, 200) / 5)

    /** 可以練習的朋友，由手機代打。 */
    data class Rival(val name: String, val pet: Mascot, val level: Int) {
        val entrant: Entrant
            get() {
                val lv = level.coerceIn(1, 10)
                return Entrant(pet, 150 + 27 * lv, 18 + 3 * lv)
            }
    }

    fun stageFoe(stage: Int): Entrant {
        val s = minOf(stage, STAGE_CAP)
        val boss = isBoss(stage)
        // 每 8 關往後挪 3 隻，關主才不會一直是同樣幾隻。
        val pet = FOES[(stage - 1 + (stage - 1) / 8 * 3) % FOES.size]
        return Entrant(
            pet = pet,
            hp = floor((105 + 3.7 * s) * (if (boss) 1.2 else 1.0)).toInt(),
            atk = floor((12 + 0.36 * s) * (if (boss) 1.05 else 1.0)).toInt(),
            boss = boss,
        )
    }

    // ---- 進行中的對戰 ----

    data class Side(
        val pet: Mascot,
        val max: Int,
        val hp: Int,
        val atk: Int,
        val energy: Int,
        val guard: Boolean = false,
        val bubble: Boolean = false,
        /** 還剩幾回合攻擊加成、麻痺。 */
        val focus: Int = 0,
        val numb: Int = 0,
        val gear: Gear? = null,
    )

    data class State(
        val seed: Int,
        val turn: Int,
        val me: Side,
        val foe: Side,
        /** 對手這回合要出的招，會先亮出來。 */
        val next: Int = BASIC,
        val itemsUsed: Int = 0,
        val itemThisTurn: Boolean = false,
        /** 分出勝負後才有值。 */
        val won: Boolean? = null,
    ) {
        fun canUse(move: Int): Boolean = won == null && me.energy >= cost(me.pet, move)
        val canItem: Boolean get() = won == null && itemsUsed < ITEMS_PER_BATTLE && !itemThisTurn
    }

    /** 發生的一件事；[after] 是那一刻之後的狀態，畫面照順序演。 */
    sealed interface Event {
        val after: State
    }

    data class Move(
        val byMe: Boolean,
        val move: Int,
        val damage: Int = 0,
        val heal: Int = 0,
        val crit: Boolean = false,
        val match: Double = 1.0,
        val blocked: Boolean = false,
        override val after: State,
    ) : Event

    data class Used(val item: Item, val heal: Int, override val after: State) : Event

    data class NextTurn(override val after: State) : Event

    /** mulberry32：回傳新種子和 0 到 1 的數。 */
    private fun roll(seed: Int): Pair<Int, Double> {
        val next = seed + 0x6d2b79f5
        var t = (next xor (next ushr 15)) * (1 or next)
        t = (t + (t xor (t ushr 7)) * (61 or t)) xor t
        return next to (t xor (t ushr 14)).toUInt().toDouble() / 4294967296.0
    }

    private fun side(e: Entrant, gear: Gear?): Side {
        val max = if (gear == Gear.BRACELET) floor(e.hp * 1.15).toInt() else e.hp
        val atk = if (gear == Gear.CLIP) floor(e.atk * 1.1).toInt() else e.atk
        return Side(e.pet, max, max, atk, energy = if (gear == Gear.BELL) 4 else 2, gear = gear)
    }

    fun start(me: Entrant, foe: Entrant, seed: Int, gear: Gear? = null): State = plan(State(seed, 1, side(me, gear), side(foe, null)))

    /** 決定對手這回合要出什麼。 */
    private fun plan(b: State): State {
        val (seed, r) = roll(b.seed)
        val f = b.foe
        val trait = fighter(f.pet).trait
        val helps = when (trait) {
            Trait.HEAL -> f.hp < f.max * 0.6
            Trait.FOCUS -> f.focus == 0
            Trait.NUMB -> b.me.numb == 0
            Trait.GUARD -> !f.guard
        }
        val next = when {
            f.energy >= MAX_ENERGY -> ULTIMATE
            helps && f.energy >= trait.cost && r < 0.2 -> HELP
            f.energy >= 2 && r < 0.55 -> ELEMENTAL
            else -> BASIC
        }
        return b.copy(seed = seed, next = next)
    }

    /** 用道具，不佔這回合的出招。 */
    fun useItem(b: State, item: Item): Pair<State, List<Event>> {
        if (!b.canItem) return b to emptyList()
        val me = when (item) {
            Item.ORANGE -> b.me.copy(hp = minOf(b.me.max, b.me.hp + floor(b.me.max * 0.4).toInt()))
            Item.TEA -> b.me.copy(energy = minOf(MAX_ENERGY, b.me.energy + 3))
            Item.CHILI -> b.me.copy(focus = 3)
            Item.BUBBLE -> b.me.copy(bubble = true)
        }
        val next = b.copy(me = me, itemsUsed = b.itemsUsed + 1, itemThisTurn = true)
        return next to listOf(Used(item, me.hp - b.me.hp, next))
    }

    private fun act(b: State, byMe: Boolean, move: Int): Move {
        var a = if (byMe) b.me else b.foe
        var d = if (byMe) b.foe else b.me
        val f = fighter(a.pet)
        a = a.copy(energy = minOf(MAX_ENERGY, a.energy - cost(a.pet, move) + if (move == BASIC) 1 else 0))
        var heal = 0
        if (move == HELP) when (f.trait) {
            Trait.GUARD -> a = a.copy(guard = true)
            Trait.FOCUS -> a = a.copy(focus = 3)
            Trait.HEAL -> {
                heal = minOf(a.max - a.hp, floor(a.max * 0.28).toInt())
                a = a.copy(hp = a.hp + heal)
            }
            Trait.NUMB -> Unit
        }
        var seed = b.seed
        var damage = 0
        var crit = false
        var match = 1.0
        var blocked = false
        if (move != HELP || f.trait == Trait.NUMB) {
            val (s1, r1) = roll(seed)
            val (s2, r2) = roll(s1)
            seed = s2
            val spread = 0.92 + 0.16 * r1
            crit = r2 < 0.1
            if (move == ELEMENTAL || move == ULTIMATE) match = matchup(f.element, fighter(d.pet).element)
            blocked = d.bubble
            val raw = a.atk * POWER[move] * match * spread * (if (crit) 1.5 else 1.0) * (if (a.focus > 0) 1.4 else 1.0) *
                (if (a.numb > 0) 0.65 else 1.0) * (if (d.guard) 0.35 else 1.0)
            if (!blocked) damage = minOf(d.hp, maxOf(1, floor(raw).toInt()))
            d = d.copy(hp = d.hp - damage, bubble = false, guard = blocked && d.guard, numb = if (move == HELP && !blocked) 2 else d.numb)
        }
        // 打完才扣自己的回合數；剛用的這一招不算。
        a = a.copy(focus = if (move == HELP && f.trait == Trait.FOCUS) a.focus else maxOf(0, a.focus - 1), numb = maxOf(0, a.numb - 1))
        val after = b.copy(seed = seed, me = if (byMe) a else d, foe = if (byMe) d else a, won = if (d.hp <= 0) byMe else null)
        return Move(byMe, move, damage, heal, crit, match, blocked, after)
    }

    /** 我方出招，接著對手出招、進入下一回合。能量不夠就不動。 */
    fun takeTurn(b: State, move: Int): Pair<State, List<Event>> {
        if (!b.canUse(move)) return b to emptyList()
        val mine = act(b, byMe = true, move)
        if (mine.after.won != null) return mine.after to listOf(mine)
        val theirs = act(mine.after, byMe = false, mine.after.next)
        val s = theirs.after
        if (s.won != null) return s to listOf(mine, theirs)
        fun rest(x: Side) = x.copy(
            energy = minOf(MAX_ENERGY, x.energy + 1),
            hp = if (x.gear == Gear.CLOVER) minOf(x.max, x.hp + floor(x.max * 0.03).toInt()) else x.hp,
        )
        val next = plan(s.copy(turn = s.turn + 1, me = rest(s.me), foe = rest(s.foe), itemThisTurn = false))
        return next to listOf(mine, theirs, NextTurn(next))
    }
}
