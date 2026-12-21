package app.fitbite.core.domain

import kotlin.random.Random

/** 「不知道吃什麼？」從收藏和最近吃過的食物隨機挑一個；有兩個以上時不會連續挑到同一個。 */
object MealRoulette {
    fun <T> pick(items: List<T>, last: T?, random: Random = Random.Default): T? {
        val pool = items.distinct()
        if (pool.isEmpty()) return null
        val choices = if (pool.size > 1 && last != null) pool.filter { it != last } else pool
        return choices[random.nextInt(choices.size)]
    }
}
