package app.fitbite.core.model

/**
 * 夥伴的裝扮。[level] 是解鎖需要的夥伴等級；等級只看有記錄的天數，
 * 不看吃多吃少，也不能用買的；[Hat.prize] 的要打贏活動的大魔王才有。[coats] 是換上異色的夥伴，一隻最多一種。
 */
data class Outfit(val hat: Hat = Hat.NONE, val scarf: Scarf = Scarf.GREEN, val prop: Prop = Prop.NONE, val coats: Set<Coat> = emptySet()) {

    enum class Hat(val labelZh: String, val level: Int, val prize: Boolean = false) {
        NONE("不戴", 1),
        FLOWER("小花", 1),
        STRAW("草帽", 2),
        BEANIE("毛帽", 3),
        CHEF("廚師帽", 4),
        PARTY("派對帽", 5),
        BERET("貝雷帽", 6),
        GRADUATION("學士帽", 7),
        HALO("光環", 8),
        HORNS("魔王角", 1, prize = true),
    }

    /** 領巾顏色：[hue] 與 [saturation] 是新的顏色，[brightness] 是和原本綠領巾相比的明暗倍率。 */
    enum class Scarf(val labelZh: String, val level: Int, val hue: Float, val saturation: Float, val brightness: Float) {
        GREEN("原本的綠", 1, 72f, 0.28f, 1f),
        CORAL("珊瑚紅", 1, 8f, 0.56f, 1.3f),
        BLUE("天空藍", 2, 210f, 0.46f, 1.22f),
        YELLOW("檸檬黃", 3, 43f, 0.62f, 1.55f),
        PURPLE("葡萄紫", 4, 268f, 0.36f, 1.18f),
        PINK("櫻花粉", 5, 345f, 0.34f, 1.5f),
    }

    enum class Prop(val labelZh: String, val level: Int) {
        NONE("不放", 1),
        BALL("海灘球", 2),
        PLANT("小盆栽", 3),
        BALLOON("氣球", 4),
        BASKET("野餐籃", 6),
    }

    /** 沒有戴東西；毛色是另外的圖，不算。 */
    val isPlain: Boolean get() = copy(coats = emptySet()) == Outfit()

    /** [pet] 換成 [coat]；null 是原本的毛色。 */
    fun with(pet: Mascot, coat: Coat?): Outfit = copy(coats = coats.filter { it.pet != pet }.toSet() + listOfNotNull(coat))
}
