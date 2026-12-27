package app.fitbite.core.domain

import app.fitbite.core.model.Mascot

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

    /** 官方寄來的信，新的放最前面；每封附一份禮物。[id] 會存起來，不要改。 */
    enum class Mail(val id: String, val title: String, val text: String) {
        MOCHI_EGG("mochi_egg", "送你一顆寵物蛋", "謝謝你在這裡好好記錄生活。這顆蛋送給你，領了之後想什麼時候孵都可以。"),
    }

    data class State(
        /** 開始有點數的那天；之前的日子只看 [pastDays]。 */
        val startDay: Long,
        /** 有點數以前，小任務全部完成的天數。 */
        val pastDays: Int = 0,
        /** 每天完成的小任務 id，全部完成的那天多一個 [ALL]。 */
        val earned: Map<Long, Set<String>> = emptyMap(),
        /** 對戰過關拿到的點數。 */
        val bonus: Int = 0,
        val spent: Int = 0,
        val items: Map<Battle.Item, Int> = emptyMap(),
        val gear: Set<Battle.Gear> = emptySet(),
        val worn: Battle.Gear? = null,
        /** 已經過了第幾關。 */
        val stage: Int = 0,
        /** 最近過關的那天，和那天過了幾關。 */
        val wonDay: Long = 0,
        val won: Int = 0,
        /** 領過哪幾封信的禮物。 */
        val claimed: Set<String> = emptySet(),
        /** 第一顆蛋孵出來了沒。 */
        val hatched: Boolean = false,
        /** 派誰對戰；沒選過就是現在的夥伴。 */
        val fighter: Mascot? = null,
        /** 每隻夥伴帶哪個絕招；沒選過就是第一個。 */
        val ults: Map<Mascot, Battle.Ult> = emptyMap(),
    ) {
        val points: Int
            get() = pastDays * FULL_DAY + earned.values.sumOf { it.size } * PER_QUEST + bonus - spent

        fun earnedOn(day: Long): Int = earned[day].orEmpty().size * PER_QUEST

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

        /** 今天還能過幾關：每天 1 關，完成一件小任務多 1 關。輸了不算。 */
        fun chances(day: Long): Int = maxOf(0, 1 + earned[day].orEmpty().count { it != ALL } - if (wonDay == day) won else 0)

        /** 過了現在這一關。 */
        fun clearStage(day: Long): State {
            if (chances(day) == 0) return this
            return copy(stage = stage + 1, bonus = bonus + Battle.winPoints(stage + 1), wonDay = day, won = (if (wonDay == day) won else 0) + 1)
        }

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

        /** 信箱裡還有幾份禮物沒領。 */
        val newMail: Int get() = Mail.entries.count { it.id !in claimed }

        fun claim(mail: Mail): State = if (mail.id in claimed) this else copy(claimed = claimed + mail.id)

        /** 領了蛋、還沒孵。 */
        val hasEgg: Boolean get() = Mail.MOCHI_EGG.id in claimed && !hatched

        /** 可以選的夥伴：糯糯要先從蛋裡孵出來。 */
        val pets: List<Mascot> get() = Mascot.entries.filter { it != Mascot.MOCHI || hatched }

        /** 等級不夠就先用第一個；[level] 是夥伴等級。 */
        fun ultOf(pet: Mascot, level: Int): Battle.Ult = ults[pet]?.takeIf { it.level <= level } ?: Battle.Ult.BLAST

        fun equip(pet: Mascot, ult: Battle.Ult): State = copy(ults = ults + (pet to ult))

        fun fighterOr(mascot: Mascot): Mascot = fighter?.takeIf { it in pets } ?: mascot
    }
}
