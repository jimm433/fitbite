package app.fitbite.core.domain

/**
 * 火鍋、自助餐、滷味這類「很難一項一項查」的外食，用份數快速估算熱量與三大營養素。
 * 數字是一般份量的大略值，畫面上要標示「估算」。
 */
object EatOutEstimator {

    data class Item(
        val key: String,
        val label: String,
        val unit: String,
        val kcal: Int,
        val proteinG: Double,
        val carbG: Double,
        val fatG: Double,
    )

    private fun item(key: String, label: String, unit: String, kcal: Int, p: Number, c: Number, f: Number) =
        Item(key, label, unit, kcal, p.toDouble(), c.toDouble(), f.toDouble())

    enum class Mode(val label: String, val entryName: String, val items: List<Item>) {
        HOTPOT(
            "火鍋",
            "火鍋",
            listOf(
                item("pork", "豬肉片", "盤", 300, 16, 0, 26),
                item("beef", "牛肉片", "盤", 280, 18, 0, 23),
                item("lean", "雞肉／海鮮", "盤", 120, 22, 2, 2.5),
                item("balls", "火鍋料（丸、餃）", "份", 200, 9, 16, 11),
                item("tofu", "豆腐／豆皮", "份", 120, 9, 3, 8),
                item("veg", "蔬菜", "盤", 50, 2, 9, 0.5),
                item("mushroom", "菇類", "盤", 30, 2, 5, 0),
                item("rice", "白飯", "碗", 280, 5, 62, 0.6),
                item("noodle", "冬粉／麵", "份", 200, 2, 47, 0.5),
                item("sauce", "沙茶／沾醬", "碟", 120, 3, 4, 10),
                item("soup", "喝湯", "碗", 0, 0, 0, 0),
            ),
        ),
        BUFFET(
            "自助餐",
            "自助餐",
            listOf(
                item("rice", "白飯", "碗", 280, 5, 62, 0.6),
                item("half_rice", "白飯（半碗）", "份", 140, 2.5, 31, 0.3),
                item("fried", "炸物（排骨、雞腿）", "份", 300, 18, 15, 19),
                item("meat", "滷／炒肉類", "份", 200, 16, 5, 13),
                item("fish", "魚", "份", 160, 20, 2, 8),
                item("egg", "蛋、豆腐", "份", 100, 8, 2, 7),
                item("veg", "炒青菜", "份", 60, 2, 6, 3.5),
                item("soup", "湯", "碗", 50, 2, 5, 2),
            ),
        ),
        BRAISED(
            "滷味",
            "滷味",
            listOf(
                item("noodle", "王子麵／泡麵", "份", 200, 4, 27, 8.5),
                item("vermicelli", "冬粉", "份", 170, 0, 42, 0),
                item("tofu", "豆干", "份", 120, 11, 4, 7),
                item("baiye", "百頁豆腐", "份", 200, 12, 5, 15),
                item("skin", "豆皮", "份", 130, 11, 4, 8),
                item("egg", "滷蛋", "顆", 75, 7, 1, 5),
                item("quail", "鳥蛋", "串", 100, 8, 1, 7),
                item("kelp", "海帶", "份", 20, 1, 4, 0),
                item("veg", "青菜／菇類", "份", 30, 2, 5, 0),
                item("blood", "米血糕", "塊", 120, 3, 25, 1),
                item("tempura", "甜不辣", "份", 160, 8, 20, 5),
                item("ball", "丸子", "顆", 40, 3, 2, 2),
                item("gizzard", "雞胗／鴨胗", "份", 100, 17, 1, 3),
                item("wing", "滷雞翅", "隻", 110, 10, 1, 7),
                item("ear", "豬耳朵", "份", 140, 15, 1, 9),
                item("intestine", "大腸頭", "份", 210, 10, 2, 18),
                item("sauce", "多淋醬汁／辣油", "份", 60, 0, 4, 5),
            ),
        ),
        FRIED(
            "鹽酥雞",
            "鹽酥雞攤",
            listOf(
                item("chicken", "鹽酥雞", "份", 450, 25, 28, 26),
                item("cutlet", "雞排", "片", 600, 38, 38, 33),
                item("wing", "炸雞翅", "隻", 160, 10, 6, 11),
                item("tempura", "甜不辣", "份", 300, 8, 35, 14),
                item("blood", "米血", "份", 250, 5, 38, 8),
                item("squid", "魷魚", "份", 280, 16, 18, 16),
                item("ball", "花枝丸", "份", 230, 9, 18, 13),
                item("fries", "薯條／地瓜條", "份", 300, 3, 38, 15),
                item("tofu", "豆干／豆腐", "份", 220, 14, 8, 15),
                item("beans", "四季豆", "份", 150, 3, 12, 10),
                item("mushroom", "杏鮑菇／香菇", "份", 170, 3, 14, 11),
                item("corn", "玉米筍／青椒", "份", 130, 2, 10, 9),
                item("skin", "炸雞皮", "份", 350, 14, 10, 28),
            ),
        ),
        STORE(
            "超商",
            "超商",
            listOf(
                item("onigiri", "御飯糰", "個", 200, 5, 38, 3),
                item("sandwich", "三明治", "個", 300, 12, 32, 14),
                item("bento", "微波便當", "個", 650, 25, 90, 21),
                item("noodle", "涼麵／微波麵", "份", 480, 16, 70, 15),
                item("hotdog", "大亨堡", "個", 350, 12, 35, 18),
                item("bread", "麵包", "個", 330, 7, 48, 12),
                item("sweet_potato", "烤地瓜", "條", 250, 3, 58, 0.5),
                item("egg", "茶葉蛋", "顆", 75, 7, 1, 5),
                item("breast", "即食雞胸肉", "包", 130, 25, 3, 2),
                item("salad", "生菜沙拉", "盒", 120, 5, 12, 5.5),
                item("oden", "關東煮", "項", 50, 3, 6, 1.5),
                item("soymilk", "無糖豆漿", "瓶", 150, 15, 7, 7),
                item("milk", "鮮奶", "瓶", 185, 9, 14, 10),
                item("yogurt", "優格／優酪乳", "瓶", 160, 7, 26, 3),
                item("latte", "拿鐵", "杯", 170, 9, 14, 8.5),
                item("fruit", "香蕉／水果盒", "份", 90, 1, 22, 0),
            ),
        ),
        BREAKFAST(
            "早餐店",
            "早餐店",
            listOf(
                item("eggcake", "蛋餅", "份", 320, 10, 36, 15),
                item("burger", "漢堡", "個", 400, 16, 40, 19),
                item("sandwich", "三明治", "份", 330, 13, 34, 15),
                item("toast", "厚片／烤吐司", "片", 300, 6, 40, 13),
                item("noodle", "鐵板麵", "份", 500, 13, 70, 18),
                item("radish", "蘿蔔糕", "份", 280, 4, 34, 14),
                item("hash", "薯餅", "片", 150, 2, 15, 9),
                item("nugget", "雞塊", "份", 250, 13, 16, 15),
                item("hotdog", "熱狗", "份", 180, 6, 8, 14),
                item("egg", "荷包蛋", "顆", 90, 7, 0.5, 7),
                item("soymilk", "豆漿（含糖）", "杯", 200, 10, 28, 5),
                item("milktea", "奶茶", "杯", 250, 3, 42, 8),
                item("blacktea", "紅茶（含糖）", "杯", 160, 0, 40, 0),
                item("coffee", "美式咖啡", "杯", 10, 0.5, 2, 0),
            ),
        ),
        BBQ(
            "燒烤",
            "燒烤吃到飽",
            listOf(
                item("beef", "牛肉", "盤", 280, 20, 1, 22),
                item("pork", "豬肉", "盤", 320, 17, 1, 28),
                item("chicken", "雞肉", "盤", 200, 22, 2, 11),
                item("seafood", "海鮮", "盤", 110, 20, 3, 2),
                item("sausage", "香腸／加工肉", "份", 250, 11, 8, 19),
                item("veg", "蔬菜／菇類", "盤", 50, 2, 9, 0.5),
                item("lettuce", "生菜", "盤", 15, 1, 3, 0),
                item("rice", "白飯", "碗", 280, 5, 62, 0.6),
                item("soup", "湯", "碗", 60, 3, 6, 2.5),
                item("dessert", "甜點／冰淇淋", "份", 200, 3, 28, 8.5),
                item("soda", "含糖飲料", "杯", 140, 0, 35, 0),
                item("sauce", "烤肉醬／沾醬", "碟", 50, 1, 11, 0),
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

    /** 三大營養素估算；火鍋湯的熱量視為脂肪為主，另外算進去。 */
    fun macros(mode: Mode, counts: Map<String, Int>, soup: SoupBase = SoupBase.CLEAR): DiaryMath.Macros {
        fun sum(sel: (Item) -> Double) = mode.items.sumOf { (counts[it.key]?.coerceAtLeast(0) ?: 0) * sel(it) }
        val soupBowls = if (mode == Mode.HOTPOT) counts["soup"]?.coerceAtLeast(0) ?: 0 else 0
        return DiaryMath.Macros(
            proteinG = sum { it.proteinG },
            carbG = sum { it.carbG },
            fatG = sum { it.fatG } + soupBowls * soup.kcalPerBowl / 9.0,
        )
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
