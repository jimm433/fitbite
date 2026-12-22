package app.fitbite.core.domain

import app.fitbite.core.model.DiaryEntry

/** 報表裡的「最常吃的食物」：只算次數，不排熱量，也不評好壞。 */
object TopFoods {
    data class Item(val name: String, val times: Int)

    fun of(entries: List<DiaryEntry>, fromDay: Long, toDay: Long, limit: Int = 5): List<Item> =
        entries.asSequence()
            .filter { it.epochDay in fromDay..toDay }
            .map { it.name.trim() }
            .filter { it.isNotEmpty() }
            .groupingBy { it }
            .eachCount()
            .filter { it.value >= 2 }
            .entries
            .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
            .take(limit)
            .map { Item(it.key, it.value) }
}
