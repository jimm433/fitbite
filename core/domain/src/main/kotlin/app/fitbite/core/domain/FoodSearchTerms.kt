package app.fitbite.core.domain

/**
 * 搜尋字詞處理：空白分開的多個關鍵字要全部符合，
 * 品牌和品名黏在一起時先分開，每個關鍵字再展開成常見同義詞（食藥署資料庫用的名稱常和日常說法不同）。
 */
object FoodSearchTerms {

    /** 每組裡的詞互為同義詞。 */
    private val SYNONYM_GROUPS: List<List<String>> = listOf(
        listOf("地瓜", "甘藷", "番薯"),
        listOf("番茄", "蕃茄", "西紅柿"),
        listOf("馬鈴薯", "洋芋", "土豆"),
        listOf("高麗菜", "甘藍", "包心菜"),
        listOf("芭樂", "番石榴"),
        listOf("鳳梨", "菠蘿"),
        listOf("花椰菜", "青花菜", "綠花椰", "花菜"),
        listOf("優格", "優酪乳", "發酵乳", "酸奶"),
        listOf("吐司", "土司"),
        listOf("白飯", "米飯", "白米飯"),
        listOf("鮭魚", "鮭"),
        listOf("鮪魚", "鮪"),
        listOf("奇異果", "獼猴桃"),
        listOf("酪梨", "鱷梨"),
        listOf("玉米", "玉蜀黍"),
        listOf("花生", "落花生"),
        listOf("豆干", "豆乾"),
        listOf("蛋", "雞蛋"),
        listOf("牛奶", "鮮乳", "鮮奶", "乳"),
        listOf("香蕉", "芎蕉"),
        listOf("茄子", "茄"),
        listOf("青江菜", "青江白菜"),
        listOf("空心菜", "蕹菜"),
        listOf("地瓜葉", "甘藷葉"),
        listOf("麥片", "燕麥"),
        listOf("鹽酥雞", "鹹酥雞"),
        listOf("珍奶", "珍珠奶茶"),
        listOf("乳清", "高蛋白"),
        listOf("抓餅", "蔥抓餅"),
        listOf("起司", "吉士", "吉事"),
    )

    private val LOOKUP: Map<String, List<String>> = buildMap {
        SYNONYM_GROUPS.forEach { group -> group.forEach { put(it, group) } }
    }

    private const val MAX_TERMS = 4

    /** 回傳每個關鍵字及其同義詞（原詞排第一），最多 [MAX_TERMS] 個關鍵字。 */
    fun expand(query: String): List<List<String>> =
        query.split(' ', '\u3000', ',', '，')
            .flatMap { FoodBrand.split(it.trim()) }
            .filter { it.isNotEmpty() }
            .distinct()
            .take(MAX_TERMS)
            .map { term -> (listOf(term) + variants(term)).distinct() }

    private fun variants(term: String): List<String> {
        FoodBrand.named(term)?.let { return listOf(it.prefix) }
        // 超商的品名多半寫「飯糰」，不寫「御飯糰」。
        return LOOKUP[term].orEmpty() + if ("御飯糰" in term) listOf(term.replace("御飯糰", "飯糰")) else emptyList()
    }
}
