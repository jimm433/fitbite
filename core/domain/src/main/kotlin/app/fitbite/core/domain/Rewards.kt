package app.fitbite.core.domain

import app.fitbite.core.model.Coat
import app.fitbite.core.model.Mascot
import app.fitbite.core.model.Outfit
import app.fitbite.core.model.Rarity
import app.fitbite.core.model.rarity
import kotlin.random.Random

/**
 * 小任務點數與對戰進度：每日小任務一件 [PER_QUEST] 點，當天全部完成再加一份。和網頁版的 rewards.js 一致，兩邊要一起改。
 * 只看小任務有沒有做到，不看吃多少、也不看體重。拿到的點數不會收回，只用來換遊戲裡的東西。
 */
object Rewards {
    const val PER_QUEST = 10

    /** 沒有好友時一天最多拿到的點數。 */
    const val FULL_DAY = 40

    /** 當天小任務全部完成。 */
    const val ALL = "all"

    /** 往回補算幾天：晚上才補記、或只用小工具記錄的日子也拿得到。 */
    const val LOOK_BACK_DAYS = 6

    /** 每種道具最多帶幾個。 */
    const val BAG_MAX = 9

    /** 抽一次異色要幾點。只能用點數，沒抽過的機會都一樣，抽過的不會再出現。 */
    const val COAT_PRICE = 200

    /** 第一次打贏活動的大魔王拿幾點。 */
    const val EVENT_POINTS = 50

    /** 只能從蛋裡孵出來的夥伴。 */
    val FROM_EGG = setOf(Mascot.MOCHI)

    /** 驚喜蛋會孵出誰；糯糯是信箱送的，不用抽。 */
    val EGG_POOL = FROM_EGG - Mascot.MOCHI

    /** 換一顆驚喜蛋要幾點。只能用點數，孵過的不會再出現。 */
    const val EGG_PRICE = 300

    /** 官方寄來的信，新的放最前面；每封附一份禮物。[id] 會存起來，不要改。 */
    enum class Mail(val id: String, val egg: Mascot, val title: String, val text: String) {
        MOCHI_EGG("mochi_egg", Mascot.MOCHI, "送你一顆寵物蛋", "謝謝你在這裡好好記錄生活。這顆蛋送給你，領了之後想什麼時候孵都可以。"),
    }

    data class State(
        /** 開始有點數的那天；之前的日子只看 [pastDays]。 */
        val startDay: Long,
        /** 有點數以前，小任務全部完成的天數。 */
        val pastDays: Int = 0,
        /** 每天完成的小任務 id，全部完成的那天多一個 [ALL]。 */
        val earned: Map<Long, Set<String>> = emptyMap(),
        /** 點數加倍的日子；記下來就一直算兩倍，活動結束也不收回。 */
        val doubled: Set<Long> = emptySet(),
        /** 對戰過關拿到的點數。 */
        val bonus: Int = 0,
        val spent: Int = 0,
        val items: Map<Battle.Item, Int> = emptyMap(),
        val gear: Set<Battle.Gear> = emptySet(),
        val worn: Battle.Gear? = null,
        /** 已經過了第幾關。 */
        val stage: Int = 0,
        /** 每關拿過哪幾顆星，一顆一個位元。 */
        val stars: Map<Int, Int> = emptyMap(),
        /** 領過哪幾封信的禮物。 */
        val claimed: Set<String> = emptySet(),
        /** 領到還沒孵的蛋、已經孵出來的夥伴。 */
        val eggs: Set<Mascot> = emptySet(),
        val hatched: Set<Mascot> = emptySet(),
        /** 抽到的異色。 */
        val coats: Set<Coat> = emptySet(),
        /** 打贏大魔王拿到的帽子。 */
        val hats: Set<Outfit.Hat> = emptySet(),
        /** 派誰對戰；沒選過就是現在的夥伴。 */
        val fighter: Mascot? = null,
        /** 每隻夥伴帶哪個絕招；沒選過就是第一個。 */
        val ults: Map<Mascot, Battle.Ult> = emptyMap(),
        /** 三對三派哪三隻、已經打贏幾支隊伍。 */
        val team: List<Mascot> = emptyList(),
        val teams: Int = 0,
    ) {
        val points: Int
            get() = pastDays * FULL_DAY + earned.keys.sumOf(::earnedOn) + bonus - spent

        fun perQuest(day: Long): Int = if (day in doubled) PER_QUEST * 2 else PER_QUEST

        fun earnedOn(day: Long): Int = earned[day].orEmpty().size * perQuest(day)

        /** 記下到 [today] 為止有加倍活動的日子；晚點才讀到活動也補得回來。 */
        fun double(events: List<PetEvent>, today: Long): State {
            val days = doubled + events.filter { it.kind == PetEvent.Kind.DOUBLE }.flatMap { maxOf(it.start, startDay)..minOf(it.end, today) }
            return if (days == doubled) this else copy(doubled = days)
        }

        /** 記下 [day] 完成的小任務；沒有新的就原封不動。 */
        fun settle(day: Long, quests: List<DailyQuests.Quest>): State {
            if (day < startDay) return this
            val done = quests.filter { it.done }.map { it.id }.toSet()
            val before = earned[day].orEmpty()
            val after = before + done + if (quests.isNotEmpty() && done.size == quests.size) setOf(ALL) else emptySet()
            return if (after == before) this else copy(earned = earned + (day to after))
        }

        private fun count(id: String): Int = earned.values.count { id in it }

        val stats: Battle.Stats
            get() = Battle.myStats(
                waterDays = pastDays + count("water"),
                mealQuests = pastDays * 2 + count("breakfast") + count("two_meals"),
            )

        /** 記下過了第 [at] 關和拿到的星星；點數只有第一次過關才有。 */
        fun clearStage(at: Int, got: List<Boolean>): State {
            if (at > stage + 1 || !got[0]) return this
            val mask = got.foldIndexed(stars[at] ?: 0) { i, m, on -> if (on) m or (1 shl i) else m }
            return copy(stage = maxOf(stage, at), bonus = bonus + if (at == stage + 1) Battle.winPoints(at) else 0, stars = stars + (at to mask))
        }

        /** 三對三：打贏第 [n] 支隊伍，點數只有第一次才有。 */
        fun clearTeam(n: Int): State = if (n == teams + 1) copy(teams = n, bonus = bonus + Battle.TEAM_POINTS) else this

        /** 打贏活動的大魔王，點數只有第一次才有；以前打贏時還沒有帽子的，再打贏一次就補上。 */
        fun beat(event: PetEvent): State {
            if (event.kind != PetEvent.Kind.BOSS) return this
            val won = copy(hats = hats + setOfNotNull(event.hat))
            return if (event.id in claimed) won else won.copy(claimed = claimed + event.id, bonus = bonus + EVENT_POINTS)
        }

        /** 上場的三隻：先照選過的，不夠就從 [first] 和其他夥伴補。 */
        fun teamOr(first: Mascot): List<Mascot> = (team + first + Mascot.entries).filter { it in pets }.distinct().take(Battle.TEAM_SIZE)

        /** 第 [at] 個位置換成 [pet]；已經在隊裡就兩隻對調。 */
        fun putInTeam(first: Mascot, at: Int, pet: Mascot): State {
            val now = teamOr(first)
            return copy(team = now.mapIndexed { i, p -> if (i == at) pet else if (p == pet) now[at] else p })
        }

        /** 第 [at] 關的三顆星拿到了沒。 */
        fun starsAt(at: Int): List<Boolean> = List(Battle.STARS.size) { (stars[at] ?: 0) shr it and 1 == 1 }

        val starCount: Int get() = stars.values.sumOf { it.countOneBits() }

        /** 點數不夠、帶滿了就不動。 */
        fun buy(item: Battle.Item): State {
            val have = items[item] ?: 0
            if (item.price > points || have >= BAG_MAX) return this
            return copy(spent = spent + item.price, items = items + (item to have + 1))
        }

        /** 買了就直接戴上。 */
        fun buy(new: Battle.Gear): State =
            if (new.price > points || new in gear) this else copy(spent = spent + new.price, gear = gear + new, worn = new)

        fun wear(which: Battle.Gear?): State = if (which == null || which in gear) copy(worn = which) else this

        fun spend(item: Battle.Item): State {
            val have = items[item] ?: 0
            return if (have > 0) copy(items = items + (item to have - 1)) else this
        }

        val canDraw: Boolean get() = points >= COAT_PRICE && coats.size < Coat.entries.size

        /** 抽一隻還沒有的異色；點數不夠或都有了就不動。 */
        fun draw(luck: Random = Random): State =
            if (canDraw) copy(spent = spent + COAT_PRICE, coats = coats + (Coat.entries - coats).random(luck)) else this

        /** 信箱要提醒的：沒領的禮物、可以領的活動蛋、還沒看過的新活動。 */
        fun newMail(events: List<PetEvent>, today: Long): Int = Mail.entries.count { it.id !in claimed } + events.count { it.fresh(this, today) }

        fun gotEgg(pet: Mascot): Boolean = pet in eggs || pet in hatched

        fun claim(mail: Mail): State = if (mail.id in claimed) this else copy(claimed = claimed + mail.id, eggs = eggs + mail.egg)

        /** 活動的蛋孵得出 [PetEvent.pet]；已經有牠了就改送驚喜蛋，全部都有了就送換一顆蛋的點數。 */
        fun claim(event: PetEvent, pool: Set<Mascot> = EGG_POOL, luck: Random = Random): State {
            if (!event.canClaim(this)) return this
            val pet = event.pet.takeIf { !gotEgg(it) } ?: roll(pool, luck)
            val got = copy(claimed = claimed + event.id)
            return if (pet == null) got.copy(bonus = bonus + EGG_PRICE) else got.copy(eggs = eggs + pet)
        }

        /** 驚喜蛋現在的機率（%）；某個稀有度都有了，就照比例分給剩下的。 */
        fun eggOdds(pool: Set<Mascot> = EGG_POOL): Map<Rarity, Double> {
            val left = pool.filterNot(::gotEgg).map { it.rarity }.toSortedSet()
            return left.associateWith { it.chance * 100.0 / left.sumOf(Rarity::chance) }
        }

        /** 先抽稀有度，再從那一種還沒有的裡面抽一隻；都有了就是 null。 */
        private fun roll(pool: Set<Mascot>, luck: Random): Mascot? {
            val left = pool.filterNot(::gotEgg)
            val kinds = left.map { it.rarity }.toSortedSet()
            if (kinds.isEmpty()) return null
            var at = luck.nextInt(kinds.sumOf(Rarity::chance))
            val kind = kinds.first { at -= it.chance; at < 0 }
            return left.filter { it.rarity == kind }.random(luck)
        }

        fun canBuyEgg(pool: Set<Mascot> = EGG_POOL): Boolean = points >= EGG_PRICE && pool.any { !gotEgg(it) }

        /** 換一顆驚喜蛋。裡面是誰現在就決定，孵到一半離開也不會變；畫面上要到孵出來才說。 */
        fun buyEgg(pool: Set<Mascot> = EGG_POOL, luck: Random = Random): State {
            if (!canBuyEgg(pool)) return this
            val pet = roll(pool, luck) ?: return this
            return copy(spent = spent + EGG_PRICE, eggs = eggs + pet)
        }

        /** 看過信箱，新活動就不再提醒。 */
        fun see(events: List<PetEvent>, today: Long): State {
            val seen = claimed + events.filter { it.on(today) }.map { it.seenId }
            return if (seen == claimed) this else copy(claimed = seen)
        }

        fun hatch(pet: Mascot): State = if (pet in eggs) copy(eggs = eggs - pet, hatched = hatched + pet) else this

        /** 可以選的夥伴：有些要先從蛋裡孵出來。 */
        val pets: List<Mascot> get() = Mascot.entries.filter { it !in FROM_EGG || it in hatched }

        /** 學會了沒：夥伴等級 [level] 到了，或闖關的星星夠了。 */
        fun knows(ult: Battle.Ult, level: Int): Boolean = ult.level <= level || starCount >= ult.stars

        /** 還沒學會就先用第一個。 */
        fun ultOf(pet: Mascot, level: Int): Battle.Ult = ults[pet]?.takeIf { knows(it, level) } ?: Battle.Ult.BLAST

        fun equip(pet: Mascot, ult: Battle.Ult): State = copy(ults = ults + (pet to ult))

        fun fighterOr(mascot: Mascot): Mascot = fighter?.takeIf { it in pets } ?: mascot
    }
}
