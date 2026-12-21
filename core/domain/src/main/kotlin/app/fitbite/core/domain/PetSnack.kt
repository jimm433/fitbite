package app.fitbite.core.domain

/** 送給好友夥伴的小點心：只是好玩的互動，跟真的飲食紀錄無關。 */
enum class PetSnack(val emoji: String, val label: String) {
    APPLE("🍎", "蘋果"),
    STRAWBERRY("🍓", "草莓"),
    BANANA("🍌", "香蕉"),
    CARROT("🥕", "紅蘿蔔"),
    WATERMELON("🍉", "西瓜"),
    CORN("🌽", "玉米"),
    ;

    val display: String get() = "$emoji $label"

    companion object {
        fun fromKey(key: String?): PetSnack? = entries.firstOrNull { it.name == key }

        /** 收到點心時的一句話。 */
        fun line(fromName: String, snack: PetSnack?): String =
            if (snack == null) "$fromName 送你的夥伴一份點心" else "$fromName 送你的夥伴一份 ${snack.display}"
    }
}
