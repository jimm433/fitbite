package app.fitbite.core.domain

/** 今天的心情，分享給好友看（只有當天有效）。 */
enum class Mood(val emoji: String, val label: String) {
    GREAT("😄", "很棒"),
    OK("🙂", "還不錯"),
    TIRED("😪", "有點累"),
    STRESSED("😣", "壓力大"),
    HUNGRY("🤤", "好餓"),
    ;

    companion object {
        fun fromKey(key: String?): Mood? = entries.firstOrNull { it.name == key }

        /** 只在設定當天顯示。 */
        fun today(key: String?, day: Long?, today: Long): Mood? = if (day == today) fromKey(key) else null
    }
}
