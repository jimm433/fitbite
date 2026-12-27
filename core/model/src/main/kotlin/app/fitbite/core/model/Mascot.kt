package app.fitbite.core.model

/** 可選的陪伴角色（KAKA Family）。 */
enum class Mascot(val nameZh: String) {
    KAKA("卡卡"),
    CAT("咪咪"),
    SHIBA("小柴"),
    PENGUIN("企企"),
    BUNNY("兔兔"),
    BEAR("熊熊"),
    FOX("狐狐"),
    PANDA("圓圓"),

    /** 從蛋裡孵出來的，沒孵之前不能選。 */
    MOCHI("糯糯"),
}

/** 角色的日常動作。 */
enum class MascotAction(val labelZh: String) {
    WAVE("揮手"),
    MEAL("吃飯"),
    WATER("喝水"),
    WALK("散步"),
    SLEEP("睡覺"),
    CHEER("歡呼"),
    FRUIT("抱蘋果"),
    REWARD("戴皇冠"),
}
