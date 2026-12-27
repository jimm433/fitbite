package app.fitbite.core.domain

import app.fitbite.core.model.DietPrefs
import app.fitbite.core.model.Food
import app.fitbite.core.model.FoodSource
import app.fitbite.core.model.FoodTag
import app.fitbite.core.model.FoodTag.*

/**
 * 判斷食物和使用者的過敏原、飲食型態、不喜歡的食物有沒有衝突。
 *
 * 外食資料有人工標示的成分，其他食物只能從名稱與分類推測，寧可多避開也不要漏掉。
 * 這只是輔助，不能保證食物不含過敏原，畫面上要一併說明。
 */
object DietCheck {

    /** 名稱裡有這些字但其實不含那種肉，比對前先拿掉。 */
    private val NOT_MEAT = listOf(
        "牛奶", "牛乳", "牛軋", "牛蒡", "牛番茄", "牛角", "牛油果", "牛肝菌", "牛舌餅",
        "雞蛋", "鴨蛋", "鵝蛋", "羊奶", "羊乳", "魚腥草", "這不是豬血糕", "魚香", "太陽蛋", "鯛魚燒",
    )

    /** 有「貝」「鮑」但不是貝類。 */
    private val NOT_MOLLUSK = listOf("貝果", "貝殼麵", "杏鮑菇", "鮑魚菇")

    /** 「牛肉片」「雞肉絲」不是豬肉；只寫「肉片」才當成豬肉。 */
    private val OTHER_MEAT = Regex("[牛羊雞鴨鵝]絞?肉")

    /** 有「奶」「乳」但不是乳製品。 */
    private val NOT_MILK = listOf("豆奶", "椰奶", "燕麥奶", "杏仁奶", "腐乳", "乳酸菌粉")

    private val KEYWORDS: List<Pair<FoodTag, List<String>>> = listOf(
        MILK to listOf("奶", "乳", "起司", "乾酪", "芝士", "拿鐵", "卡布奇諾", "優格", "布丁", "冰淇淋", "巧克力", "蛋糕", "披薩", "焗烤", "白醬"),
        EGG to listOf("蛋", "美乃滋", "沙拉醬", "布丁", "泡芙", "鬆餅", "銅鑼燒", "蝦捲", "鍋燒麵", "意麵"),
        PEANUT to listOf("花生", "沙茶", "宮保", "沙嗲"),
        NUT to listOf("堅果", "杏仁", "扁桃仁", "腰果", "核桃", "榛果", "開心果", "夏威夷豆", "松子", "胡桃"),
        SESAME to listOf("芝麻", "麻醬", "香油", "麻油", "胡麻"),
        SOY to listOf(
            "黃豆", "毛豆", "大豆", "黑豆", "豆腐", "豆漿", "豆皮", "豆干", "豆乾", "豆花", "豆包", "豆奶", "豆豉", "豆棗",
            "豆酥", "豆瓣", "味噌", "醬油", "納豆", "天貝", "素雞", "素肉", "素食", "滷", "照燒", "紅燒",
        ),
        GLUTEN to listOf(
            "麵", "麥", "麩", "餅", "吐司", "饅頭", "包子", "湯包", "小籠包", "叉燒包", "豆沙包", "芝麻包", "花捲", "銀絲卷",
            "水餃", "餃", "餛飩", "燒賣", "鍋貼", "蛋糕", "派", "披薩", "漢堡", "三明治", "堡", "油條", "春捲", "酥", "天婦羅",
            "炸", "雞塊", "雞排", "啤酒", "醬油", "壽司", "滷",
        ),
        CRUSTACEAN to listOf("蝦", "蟹", "龍蝦", "蟳", "海鮮", "什錦", "沙茶", "XO醬"),
        MOLLUSK to listOf(
            "蛤", "蜆", "牡蠣", "蚵", "蠔", "花枝", "魷", "章魚", "烏賊", "墨魚", "透抽", "小卷", "中卷", "鎖管", "軟翅", "鮑",
            "九孔", "干貝", "扇貝", "淡菜", "螺", "蟶", "貝", "蝸牛", "西施舌", "海鮮", "什錦",
        ),
        FISH to listOf(
            "魚", "鮪", "鮭", "鯖", "鱈", "鯛", "鰻", "鱸", "鮮味露", "柴魚", "鰹", "旗魚", "虱目", "魩仔", "海鮮", "甜不辣",
            "天婦羅", "關東煮", "生魚片", "味噌湯", "沙茶",
        ),
        MANGO to listOf("芒果", "檬果"),
        BEEF to listOf("牛"),
        PORK to listOf(
            "豬", "培根", "火腿", "香腸", "熱狗", "臘肉", "叉燒", "排骨", "控肉", "焢肉", "滷肉", "肉燥", "肉鬆", "貢丸", "肉圓",
            "肉羹", "獅子頭", "五花", "里肌", "燒肉", "肉脯", "肉粽", "米糕", "小籠包", "湯包", "燒賣", "鍋貼", "水餃", "餛飩",
            "肉包", "絞肉", "肉絲", "肉片", "肉丸", "肉醬", "蘿蔔糕",
        ),
        POULTRY to listOf("雞", "鴨", "鵝", "火雞", "鳳爪", "鴿"),
        LAMB to listOf("羊"),
        ALCOHOL to listOf("酒", "威士忌", "高粱", "清酒", "琴通寧"),
    )

    private val MEAT_TAGS = setOf(BEEF, PORK, POULTRY, LAMB)
    private val SEAFOOD_TAGS = setOf(CRUSTACEAN, MOLLUSK, FISH)

    fun tagsOf(food: Food): Set<FoodTag> {
        // 外食已有人工標示，不再用名稱推測。
        if (food.source == FoodSource.COMMON) return food.tags
        if (food.source == FoodSource.BRAND) {
            // 品牌名稱裡的字（麥當勞的麥、漢堡王的漢堡）不是成分；店家沒列的再由品名補。
            return food.tags + infer(FoodBrand.shortName(food), "")
        }
        return food.tags + infer(food.nameZh + " " + food.alias, food.category)
    }

    internal fun infer(name: String, category: String): Set<FoodTag> {
        val vegetarian = "素食" in name || "素肉" in name || "素雞" in name || "素菜" in name || "素沙茶" in name
        val meatName = NOT_MEAT.fold(name) { acc, w -> acc.replace(w, " ") }
        val milkName = NOT_MILK.fold(name) { acc, w -> acc.replace(w, " ") }
        val molluskName = NOT_MOLLUSK.fold(name) { acc, w -> acc.replace(w, " ") }
        val tags = mutableSetOf<FoodTag>()
        KEYWORDS.forEach { (tag, words) ->
            val text = when (tag) {
                PORK -> OTHER_MEAT.replace(meatName, " ")
                in MEAT_TAGS, FISH -> meatName
                MILK -> milkName
                MOLLUSK -> molluskName
                else -> name
            }
            if (words.any { it in text }) tags += tag
        }
        // 用分類補足名稱看不出來的。
        when (category) {
            "肉類" -> if (tags.none { it in MEAT_TAGS }) tags += MEAT_TAGS
            "魚貝類" -> if (tags.none { it in SEAFOOD_TAGS }) tags += FISH
            "蛋類" -> tags += EGG
            "乳品類" -> tags += MILK
            "糕餅點心類" -> tags += setOf(GLUTEN, EGG, MILK)
        }
        if (vegetarian) tags -= MEAT_TAGS + SEAFOOD_TAGS
        return tags
    }

    /** 和偏好衝突的原因，例如「花生」「不喜歡香菜」；沒有衝突時是空清單。 */
    fun conflicts(food: Food, prefs: DietPrefs): List<String> {
        if (prefs.isEmpty) return emptyList()
        val hit = tagsOf(food).filter { it in prefs.excludedTags }.sortedBy { it.ordinal }.map { it.labelZh }
        val text = food.nameZh + " " + food.alias
        val disliked = prefs.dislikes.filter { it.isNotBlank() && text.contains(it.trim(), ignoreCase = true) }
        return hit + disliked.map { "不喜歡的「${it.trim()}」" }
    }

    fun allowed(food: Food, prefs: DietPrefs): Boolean = conflicts(food, prefs).isEmpty()

    /** 「可能含有：花生、蝦蟹」；沒有衝突時 null。 */
    fun warning(food: Food, prefs: DietPrefs): String? =
        conflicts(food, prefs).takeIf { it.isNotEmpty() }?.joinToString("、", prefix = "可能含有：")

    /** 把「香菜、苦瓜 茄子」這樣的輸入拆成一個個關鍵字。 */
    fun parseDislikes(text: String): List<String> =
        text.split(Regex("[、，,;；\\s]+")).map { it.trim() }.filter { it.isNotEmpty() }.distinct().take(30)
}
