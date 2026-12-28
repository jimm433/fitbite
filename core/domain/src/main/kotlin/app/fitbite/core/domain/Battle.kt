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

    /**
     * 絕招的四種打法，一次帶一種。[level] 是夥伴幾級學會，闖關拿到 [stars] 顆星也會；夥伴等級只看記錄了幾天，不看吃多少。
     * 必殺技一場只能放一次，放完換回第一個絕招。
     */
    enum class Ult(val level: Int, val stars: Int, val cost: Int, val power: Double, val short: String, val text: String) {
        BLAST(1, 0, 5, 3.4, "威力強大", "威力強大的一擊"),
        DRAIN(2, 10, 4, 2.1, "打完補血", "打出多少傷害，就回復一半的體力"),
        PIERCE(4, 40, 3, 2.4, "無視防護", "花的能量少，擋住傷害和泡泡盾都沒用"),
        FINAL(6, 100, 5, 5.0, "一場一次", "必殺技，最強的一擊，一場只能放一次"),
    }

    /** [moves] 依序是普通、屬性、輔助；[ults] 照 [Ult] 的順序。 */
    class Fighter(val element: Element, val trait: Trait, val moves: List<String>, val ults: List<String>)

    fun fighter(pet: Mascot): Fighter = checkNotNull(FIGHTERS[pet])

    private val FIGHTERS = mapOf(
        Mascot.KAKA to Fighter(Element.WATER, Trait.HEAL, listOf("肚肚撞", "溫泉水柱", "泡湯休息"), listOf("大湧泉", "暖泉擁抱", "水花連打", "卡卡大海嘯")),
        Mascot.CAT to Fighter(Element.BOLT, Trait.NUMB, listOf("貓貓拳", "靜電毛毛", "呼嚕電波"), listOf("九命閃電", "貓薄荷時光", "閃電貓步", "萬雷貓王")),
        Mascot.SHIBA to Fighter(Element.FIRE, Trait.FOCUS, listOf("頭槌", "熱血衝刺", "搖尾打氣"), listOf("烈焰柴柴", "太陽曬毛", "烈火三連咬", "柴犬流星雨")),
        Mascot.PENGUIN to Fighter(Element.WATER, Trait.GUARD, listOf("滑冰撞", "冰水噴射", "冰磚牆"), listOf("南極大浪", "冰涼特飲", "滑壘突擊", "冰河世紀")),
        Mascot.BUNNY to Fighter(Element.GRASS, Trait.HEAL, listOf("兔子踢", "蘿蔔飛彈", "啃啃青草"), listOf("月光花海", "花蜜午茶", "蹦蹦連踢", "滿月花神")),
        Mascot.BEAR to Fighter(Element.EARTH, Trait.GUARD, listOf("熊抱", "落石滾滾", "蜂蜜護甲"), listOf("大地震", "冬眠補眠", "岩石重拳", "山神之怒")),
        Mascot.FOX to Fighter(Element.FIRE, Trait.NUMB, listOf("尾巴掃", "狐火", "迷惑眨眼"), listOf("千狐火雨", "溫暖狐燈", "幻影快攻", "九尾天火")),
        Mascot.PANDA to Fighter(Element.GRASS, Trait.FOCUS, listOf("翻滾", "竹葉飛刀", "竹林冥想"), listOf("萬竹齊發", "竹筍大餐", "竹節連打", "翠竹神龍")),
        Mascot.MOCHI to Fighter(Element.BOLT, Trait.GUARD, listOf("黏黏彈", "麻麻電", "軟Q防護"), listOf("雷神大麻薯", "奶油充電", "彈彈衝撞", "超級麻糬雷")),
    )

    const val MAX_ENERGY = 5
    const val BASIC = 0
    const val ELEMENTAL = 1
    const val HELP = 2
    const val ULTIMATE = 3

    fun cost(pet: Mascot, move: Int, ult: Ult = Ult.BLAST): Int = when (move) {
        BASIC -> 0
        ELEMENTAL -> 2
        HELP -> fighter(pet).trait.cost
        else -> ult.cost
    }

    fun moveName(pet: Mascot, move: Int, ult: Ult = Ult.BLAST): String =
        fighter(pet).let { if (move == ULTIMATE) it.ults[ult.ordinal] else it.moves[move] }

    private val POWER = doubleArrayOf(1.0, 1.8, 0.5)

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

    /** 一個世界：場地是 [element]，[foes] 是每關的對手。 */
    class World(val nameZh: String, val element: Element, val foes: List<Mascot>)

    /** 五個世界照順序闖，每個 10 關；五個都過了，再來一輪困難的。第 5、10 關是關主。 */
    val WORLDS = listOf(
        World("青青草原", Element.GRASS, listOf(Mascot.BUNNY, Mascot.CAT, Mascot.PANDA, Mascot.KAKA, Mascot.BUNNY, Mascot.SHIBA, Mascot.PANDA, Mascot.BEAR, Mascot.BUNNY, Mascot.PANDA)),
        World("浪花海灘", Element.WATER, listOf(Mascot.KAKA, Mascot.PENGUIN, Mascot.BUNNY, Mascot.KAKA, Mascot.PENGUIN, Mascot.CAT, Mascot.KAKA, Mascot.FOX, Mascot.PENGUIN, Mascot.KAKA)),
        World("落日荒漠", Element.EARTH, listOf(Mascot.BEAR, Mascot.SHIBA, Mascot.PANDA, Mascot.BEAR, Mascot.PENGUIN, Mascot.CAT, Mascot.BEAR, Mascot.FOX, Mascot.KAKA, Mascot.BEAR)),
        World("閃電夜原", Element.BOLT, listOf(Mascot.CAT, Mascot.FOX, Mascot.BUNNY, Mascot.CAT, Mascot.PENGUIN, Mascot.BEAR, Mascot.CAT, Mascot.PANDA, Mascot.SHIBA, Mascot.CAT)),
        World("火山之心", Element.FIRE, listOf(Mascot.SHIBA, Mascot.FOX, Mascot.BEAR, Mascot.SHIBA, Mascot.FOX, Mascot.KAKA, Mascot.SHIBA, Mascot.CAT, Mascot.FOX, Mascot.SHIBA)),
    )
    const val PER_WORLD = 10
    val LAST_STAGE = WORLDS.size * PER_WORLD * 2

    /** 第幾關在哪裡：[world] 是第幾個世界、[at] 是裡面第幾關（從 0 算）、[hard] 是第二輪。 */
    data class Place(val world: Int, val at: Int, val hard: Boolean)

    fun placeOf(stage: Int) = Place((stage - 1) / PER_WORLD % WORLDS.size, (stage - 1) % PER_WORLD, stage > LAST_STAGE / 2)

    /** 每關的特別規則。 */
    enum class Rule(val nameZh: String, val text: String) {
        CHARGED("蓄勢待發", "對手一開始能量就是滿的"),
        NO_ITEM("空手上陣", "不能用道具"),
        SHIELD("銅牆鐵壁", "對手每 3 回合張開一次防護"),
        LIMIT("限時挑戰", "10 回合內要打贏"),
        REGEN("越睡越飽", "對手每回合回復 4% 體力"),
        DRY("從零開始", "你一開始沒有能量"),
        RAGE("絕地反擊", "對手體力剩一半時，攻擊多 40%"),
    }

    private const val TURN_LIMIT = 10
    private val STAGE_RULES =
        listOf(null, Rule.CHARGED, Rule.NO_ITEM, Rule.SHIELD, null, Rule.LIMIT, Rule.REGEN, Rule.DRY, Rule.RAGE, null)

    /** 三顆星。拿過的星星會留著，不用一次拿齊。 */
    val STARS = listOf("打贏", "8 回合內打贏", "體力剩一半以上")

    fun starsOf(b: State): List<Boolean> =
        if (b.won == true) listOf(true, b.turn <= 8, b.me.hp * 2 >= b.me.max) else listOf(false, false, false)

    private const val BOSS_EVERY = 5

    fun isBoss(stage: Int): Boolean = stage % BOSS_EVERY == 0
    fun winPoints(stage: Int): Int = if (isBoss(stage)) 20 else 5

    /** 上場的一隻：角色、體力、攻擊、帶哪個絕招。 */
    data class Entrant(val pet: Mascot, val hp: Int, val atk: Int, val boss: Boolean = false, val ult: Ult = Ult.BLAST)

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

    fun stageRule(stage: Int): Rule? = STAGE_RULES[placeOf(stage).at]

    fun stageField(stage: Int): Element = WORLDS[placeOf(stage).world].element

    fun stageFoe(stage: Int): Entrant {
        val (world, at, hard) = placeOf(stage)
        val boss = isBoss(stage)
        return Entrant(
            pet = WORLDS[world].foes[at],
            hp = floor((105 + 3.7 * stage) * (if (boss) 1.2 else 1.0)).toInt(),
            atk = floor((12 + 0.36 * stage) * (if (boss) 1.05 else 1.0)).toInt(),
            boss = boss,
            ult = when {
                at == PER_WORLD - 1 -> Ult.FINAL
                boss -> Ult.entries[1 + world % 2]
                hard -> Ult.entries[at % 3]
                else -> Ult.BLAST
            },
        )
    }

    /** 活動的大魔王 [pet]：和打到第 [stage] 關的人差不多強，剛開始玩的人也打得贏。 */
    fun eventFoe(pet: Mascot, stage: Int): Entrant {
        val at = stage.coerceIn(5, LAST_STAGE)
        return Entrant(pet, floor((105 + 3.7 * at) * 1.2).toInt(), floor((12 + 0.36 * at) * 1.05).toInt(), boss = true, ult = Ult.FINAL)
    }

    /** 三對三的隊伍；最後一隻是隊長。 */
    data class Team(val name: String, val pets: List<Mascot>)

    const val TEAM_SIZE = 3

    /** 十支隊伍照順序打，打完再來更強的。 */
    val TEAMS: List<Team> = listOf(
        Team("草地好朋友", listOf(Mascot.PANDA, Mascot.KAKA, Mascot.BUNNY)),
        Team("海灘派對", listOf(Mascot.BUNNY, Mascot.PENGUIN, Mascot.KAKA)),
        Team("山林守護隊", listOf(Mascot.PANDA, Mascot.FOX, Mascot.BEAR)),
        Team("夜貓俱樂部", listOf(Mascot.PENGUIN, Mascot.MOCHI, Mascot.CAT)),
        Team("熱血三人組", listOf(Mascot.BEAR, Mascot.FOX, Mascot.SHIBA)),
        Team("點心聯盟", listOf(Mascot.KAKA, Mascot.BEAR, Mascot.MOCHI)),
        Team("冰上冒險隊", listOf(Mascot.CAT, Mascot.KAKA, Mascot.PENGUIN)),
        Team("竹林道場", listOf(Mascot.SHIBA, Mascot.BUNNY, Mascot.PANDA)),
        Team("月夜狐火", listOf(Mascot.CAT, Mascot.SHIBA, Mascot.FOX)),
        Team("五湖四海隊", listOf(Mascot.SHIBA, Mascot.BEAR, Mascot.KAKA)),
    )
    val LAST_TEAM = TEAMS.size * 3
    const val TEAM_POINTS = 10
    const val TEAM_ITEMS = 3

    fun teamAt(n: Int): Team = TEAMS[(n - 1) % TEAMS.size]

    /** 第 [n] 支隊伍（從 1 算）的三隻夥伴。 */
    fun teamFoes(n: Int): List<Entrant> = teamAt(n).pets.mapIndexed { i, pet ->
        val captain = i == TEAM_SIZE - 1
        Entrant(
            pet = pet,
            hp = floor((115 + 4.5 * n) * (if (captain) 1.2 else 1.0)).toInt(),
            atk = floor(15 + 0.85 * n).toInt(),
            ult = if (captain) Ult.FINAL else Ult.entries[(n + i) % 3],
        )
    }

    fun teamField(n: Int): Element = fighter(teamAt(n).pets.last()).element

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
        val ult: Ult = Ult.BLAST,
    ) {
        fun cost(move: Int): Int = cost(pet, move, ult)
        fun moveName(move: Int): String = moveName(pet, move, ult)
    }

    data class State(
        val seed: Int,
        val turn: Int,
        val me: Side,
        val foe: Side,
        /** 對手這回合要出的招，會先亮出來。 */
        val next: Int = BASIC,
        val rule: Rule? = null,
        val itemsUsed: Int = 0,
        val itemThisTurn: Boolean = false,
        val items: Int = ITEMS_PER_BATTLE,
        /** 三對三時在旁邊等的夥伴；倒下的也留在這裡。 */
        val bench: List<Side> = emptyList(),
        val foes: List<Side> = emptyList(),
        val swapped: Boolean = false,
        /** 分出勝負後才有值。 */
        val won: Boolean? = null,
    ) {
        fun canUse(move: Int): Boolean = won == null && me.hp > 0 && me.energy >= me.cost(move)
        val canItem: Boolean get() = won == null && me.hp > 0 && rule != Rule.NO_ITEM && itemsUsed < items && !itemThisTurn

        /** 換人不佔出招，每回合一次；倒下時不算次數。 */
        fun canSwap(i: Int): Boolean = won == null && (bench.getOrNull(i)?.hp ?: 0) > 0 && (me.hp <= 0 || !swapped)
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
        /** 放的是哪個絕招；不是絕招就沒有。 */
        val ult: Ult? = null,
        val name: String,
        override val after: State,
    ) : Event

    data class Used(val item: Item, val heal: Int, override val after: State) : Event

    /** 換人上場。 */
    data class Swap(val byMe: Boolean, override val after: State) : Event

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
        return Side(e.pet, max, max, atk, energy = if (gear == Gear.BELL) 4 else 2, gear = gear, ult = e.ult)
    }

    fun start(me: Entrant, foe: Entrant, seed: Int, gear: Gear? = null, rule: Rule? = null): State {
        val mine = side(me, gear).let { if (rule == Rule.DRY) it.copy(energy = 0) else it }
        val theirs = side(foe, null).let { if (rule == Rule.CHARGED) it.copy(energy = MAX_ENERGY) else it }
        return plan(State(seed, 1, mine, theirs, rule = rule))
    }

    /** 三對三：第一隻先上場，其他的在旁邊等。能量整隊共用。 */
    fun startTeams(mine: List<Entrant>, theirs: List<Entrant>, seed: Int, gear: Gear? = null): State =
        start(mine.first(), theirs.first(), seed, gear).copy(bench = mine.drop(1).map { side(it, gear) }, foes = theirs.drop(1).map { side(it, null) }, items = TEAM_ITEMS)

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
            f.energy >= f.cost(ULTIMATE) -> ULTIMATE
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

    /** 上場的 [off] 和旁邊第 [i] 隻交換：能量跟著隊伍走，身上的效果會消失。 */
    private fun enter(off: Side, bench: List<Side>, i: Int): Pair<Side, List<Side>> =
        bench[i].copy(energy = off.energy) to bench.toMutableList().also { it[i] = off.copy(guard = false, bubble = false, focus = 0, numb = 0) }

    fun swapIn(b: State, i: Int): Pair<State, List<Event>> {
        if (!b.canSwap(i)) return b to emptyList()
        val (me, bench) = enter(b.me, b.bench, i)
        val next = b.copy(me = me, bench = bench, swapped = b.swapped || b.me.hp > 0)
        return next to listOf(Swap(byMe = true, next))
    }

    private fun act(b: State, byMe: Boolean, move: Int): Move {
        var a = if (byMe) b.me else b.foe
        var d = if (byMe) b.foe else b.me
        val f = fighter(a.pet)
        val ult = a.ult.takeIf { move == ULTIMATE }
        val name = a.moveName(move)
        a = a.copy(energy = minOf(MAX_ENERGY, a.energy - a.cost(move) + if (move == BASIC) 1 else 0))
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
            // 快攻型的絕招直接穿過防護，防護會留著。
            val pierce = ult == Ult.PIERCE
            blocked = d.bubble && !pierce
            val raw = a.atk * (ult?.power ?: POWER[move]) * match * spread * (if (crit) 1.5 else 1.0) * (if (a.focus > 0) 1.4 else 1.0) *
                (if (b.rule == Rule.RAGE && !byMe && a.hp * 2 <= a.max) 1.4 else 1.0) *
                (if (a.numb > 0) 0.65 else 1.0) * (if (d.guard && !pierce) 0.35 else 1.0)
            if (!blocked) damage = minOf(d.hp, maxOf(1, floor(raw).toInt()))
            d = d.copy(hp = d.hp - damage, bubble = d.bubble && pierce, guard = d.guard && (blocked || pierce), numb = if (move == HELP && !blocked) 2 else d.numb)
            if (ult == Ult.DRAIN) {
                heal = minOf(a.max - a.hp, damage / 2)
                a = a.copy(hp = a.hp + heal)
            }
            if (ult == Ult.FINAL) a = a.copy(ult = Ult.BLAST)
        }
        // 打完才扣自己的回合數；剛用的這一招不算。
        a = a.copy(focus = if (move == HELP && f.trait == Trait.FOCUS) a.focus else maxOf(0, a.focus - 1), numb = maxOf(0, a.numb - 1))
        val after = b.copy(seed = seed, me = if (byMe) a else d, foe = if (byMe) d else a, won = if (d.hp <= 0 && (if (byMe) b.foes else b.bench).all { it.hp <= 0 }) byMe else null)
        return Move(byMe, move, damage, heal, crit, match, blocked, ult, name, after)
    }

    /** 我方出招，接著對手出招、進入下一回合。能量不夠就不動。 */
    fun takeTurn(b: State, move: Int): Pair<State, List<Event>> {
        if (!b.canUse(move)) return b to emptyList()
        val mine = act(b, byMe = true, move)
        if (mine.after.won != null) return mine.after to listOf(mine)
        val theirs = if (mine.after.foe.hp <= 0) {
            // 對手倒下就換下一隻上來，這回合不出招。
            val (foe, foes) = enter(mine.after.foe, mine.after.foes, mine.after.foes.indexOfFirst { it.hp > 0 })
            Swap(byMe = false, mine.after.copy(foe = foe, foes = foes))
        } else {
            act(mine.after, byMe = false, mine.after.next)
        }
        val s = theirs.after
        if (s.won != null) return s to listOf(mine, theirs)
        // 限時的關卡，時間到了就輸。
        if (s.rule == Rule.LIMIT && s.turn >= TURN_LIMIT) {
            val over = s.copy(won = false)
            return over to listOf(mine, theirs, NextTurn(over))
        }
        fun rest(x: Side) = x.copy(
            energy = minOf(MAX_ENERGY, x.energy + 1),
            hp = if (x.gear == Gear.CLOVER && x.hp > 0) minOf(x.max, x.hp + floor(x.max * 0.03).toInt()) else x.hp,
        )
        var foe = rest(s.foe)
        if (s.rule == Rule.REGEN) foe = foe.copy(hp = minOf(foe.max, foe.hp + floor(foe.max * 0.04).toInt()))
        if (s.rule == Rule.SHIELD && (s.turn + 1) % 3 == 0) foe = foe.copy(guard = true)
        val next = plan(s.copy(turn = s.turn + 1, me = rest(s.me), foe = foe, itemThisTurn = false, swapped = false))
        return next to listOf(mine, theirs, NextTurn(next))
    }
}
