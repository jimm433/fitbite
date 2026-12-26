package app.fitbite.core.domain

/** 採購清單：把計畫裡的食材加總，扣掉冰箱已有的。 */
object ShoppingList {
    data class Line(val name: String, val amount: String)

    private val AMOUNT = Regex("""^([\d.]+)\s*([^/\s].*)$""")

    /** 「鮭魚」和「鮭魚切片」、「雞蛋」和「雞蛋」視為同一樣。 */
    fun sameItem(a: String, b: String): Boolean {
        val x = a.trim()
        val y = b.trim()
        if (x.isEmpty() || y.isEmpty()) return false
        return x == y || (minOf(x.length, y.length) >= 2 && (x in y || y in x))
    }

    /** 同名食材相加；單位不同或寫「半根」這種的就分開列在後面。 */
    fun merge(items: List<Pair<String, String>>): List<Line> =
        items.groupBy({ it.first.trim() }, { it.second.trim() }).map { (name, amounts) ->
            val numeric = amounts.mapNotNull { AMOUNT.find(it)?.destructured?.let { (n, u) -> n.toDoubleOrNull()?.let { v -> u.trim() to v } } }
            val other = amounts.filter { a -> AMOUNT.find(a)?.groupValues?.get(1)?.toDoubleOrNull() == null }
            val summed = numeric.groupBy({ it.first }, { it.second }).map { (unit, values) -> "${format(values.sum())} $unit" }
            Line(name, (summed + other).joinToString("＋"))
        }

    fun forRecipes(recipes: List<Recipe>, pantry: List<String>): List<Line> =
        merge(recipes.flatMap { it.ingredients }).filterNot { line -> pantry.any { it.trim() == line.name || sameItem(it, line.name) } }

    private fun format(v: Double): String = if (v % 1.0 == 0.0) v.toInt().toString() else "%.1f".format(v)
}
