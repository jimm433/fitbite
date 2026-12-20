package app.fitbite.core.domain

/**
 * 火鍋、自助餐這類「很難一項一項查」的外食，用份數快速估算熱量。
 * 數字是一般份量的大略值，畫面上要標示「估算」。
 */
object EatOutEstimator {

    data class Item(val key: String, val label: String, val unit: String, val kcal: Int)

    enum class Mode(val label: String, val entryName: String, val items: List<Item>) {
        HOTPOT(
            "火鍋",
            "火鍋",
            listOf(
                Item("pork", "豬肉片", "盤", 300),
                Item("beef", "牛肉片", "盤", 280),
                Item("lean", "雞肉／海鮮", "盤", 120),
                Item("balls", "火鍋料（丸、餃）", "份", 200),
                Item("tofu", "豆腐／豆皮", "份", 120),
                Item("veg", "蔬菜", "盤", 50),
                Item("mushroom", "菇類", "盤", 30),
                Item("rice", "白飯", "碗", 280),
                Item("noodle", "冬粉／麵", "份", 200),
                Item("sauce", "沙茶／沾醬", "碟", 120),
                Item("soup", "喝湯", "碗", 0),
            ),
        ),
        BUFFET(
            "自助餐",
            "自助餐",
            listOf(
                Item("rice", "白飯", "碗", 280),
                Item("half_rice", "白飯（半碗）", "份", 140),
                Item("fried", "炸物（排骨、雞腿）", "份", 300),
                Item("meat", "滷／炒肉類", "份", 200),
                Item("fish", "魚", "份", 160),
                Item("egg", "蛋、豆腐", "份", 100),
                Item("veg", "炒青菜", "份", 60),
                Item("soup", "湯", "碗", 50),
            ),
        ),
    }

    /** 火鍋湯底：喝一碗湯的熱量。 */
    enum class SoupBase(val label: String, val kcalPerBowl: Int) {
        CLEAR("清湯／昆布", 20),
        TOMATO("番茄", 60),
        PICKLED("酸菜白肉", 80),
        SHACHA("石頭／沙茶", 120),
        MILK("牛奶", 120),
        SPICY("麻辣", 150),
    }

    fun kcal(mode: Mode, counts: Map<String, Int>, soup: SoupBase = SoupBase.CLEAR): Int =
        mode.items.sumOf { item ->
            val n = counts[item.key]?.coerceAtLeast(0) ?: 0
            val per = if (mode == Mode.HOTPOT && item.key == "soup") soup.kcalPerBowl else item.kcal
            n * per
        }

    /** 記錄用名稱，例如「火鍋・麻辣（豬肉片 2 盤、蔬菜 1 盤）」。 */
    fun name(mode: Mode, counts: Map<String, Int>, soup: SoupBase = SoupBase.CLEAR): String {
        val parts = mode.items.mapNotNull { item ->
            val n = counts[item.key] ?: 0
            if (n > 0) "${item.label.substringBefore('（')} $n ${item.unit}" else null
        }
        val head = if (mode == Mode.HOTPOT) "${mode.entryName}・${soup.label.substringBefore('／')}" else mode.entryName
        val detail = parts.take(4).joinToString("、") + if (parts.size > 4) "…" else ""
        return if (detail.isEmpty()) head else "$head（$detail）"
    }
}
