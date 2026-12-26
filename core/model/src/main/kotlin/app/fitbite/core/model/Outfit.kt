package app.fitbite.core.model

/**
 * 夥伴的裝扮。[level] 是解鎖需要的夥伴等級；等級只看有記錄的天數，
 * 不看吃多吃少，也不能用買的。
 */
data class Outfit(val hat: Hat = Hat.NONE, val scarf: Scarf = Scarf.GREEN, val prop: Prop = Prop.NONE) {

    enum class Hat(val labelZh: String, val level: Int) {
        NONE("不戴", 1),
        FLOWER("小花", 1),
        STRAW("草帽", 2),
        BEANIE("毛帽", 3),
        CHEF("廚師帽", 4),
        PARTY("派對帽", 5),
        BERET("貝雷帽", 6),
        GRADUATION("學士帽", 7),
        HALO("光環", 8),
    }

    /** 領巾顏色：[hue] 是新的色相，飽和度與亮度依倍率調整。 */
    enum class Scarf(val labelZh: String, val level: Int, val hue: Float, val saturation: Float, val brightness: Float) {
        GREEN("原本的綠", 1, 95f, 1f, 1f),
        CORAL("珊瑚紅", 1, 12f, 2f, 1.25f),
        BLUE("天空藍", 2, 212f, 1.7f, 1.15f),
        YELLOW("檸檬黃", 3, 44f, 2.2f, 1.45f),
        PURPLE("葡萄紫", 4, 270f, 1.3f, 1.15f),
        PINK("櫻花粉", 5, 342f, 1.3f, 1.45f),
    }

    enum class Prop(val labelZh: String, val level: Int) {
        NONE("不放", 1),
        BALL("海灘球", 2),
        PLANT("小盆栽", 3),
        BALLOON("氣球", 4),
        BASKET("野餐籃", 6),
    }

    val isPlain: Boolean get() = this == Outfit()
}
