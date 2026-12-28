package app.fitbite.core.model

/** 用點數抽到的異色，只有樣子不同，能力和原本的 [pet] 一樣。名稱會存起來，不要改。 */
enum class Coat(val pet: Mascot, val nameZh: String) {
    SNOW(Mascot.KAKA, "雪白卡卡"),
    MILKTEA(Mascot.SHIBA, "奶茶小柴"),
    BLUEBERRY(Mascot.BEAR, "藍莓熊熊"),
    SAKURA(Mascot.FOX, "櫻花狐狐"),
}

/** [pet] 現在換上哪個異色；沒有就是原本的樣子。 */
fun Iterable<Coat>.of(pet: Mascot): Coat? = firstOrNull { it.pet == pet }

fun Mascot.nameIn(coats: Iterable<Coat>): String = coats.of(this)?.nameZh ?: nameZh
