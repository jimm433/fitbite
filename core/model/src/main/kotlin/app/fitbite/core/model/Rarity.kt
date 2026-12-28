package app.fitbite.core.model

/** 寵物的稀有度。[chance] 是驚喜蛋孵到這一種的機率（%）；只影響好不好抽和出場效果，能力都一樣。和網頁版的 RARITIES 一致。 */
enum class Rarity(val nameZh: String, val chance: Int) {
    COMMON("常見", 55),
    RARE("稀有", 30),
    SUPER("超稀有", 12),
    LEGEND("傳說", 3),
}

val Mascot.rarity: Rarity
    get() = when (this) {
        Mascot.MOCHI -> Rarity.RARE
        else -> Rarity.COMMON
    }
