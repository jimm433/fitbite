package app.fitbite.core.domain

import java.time.LocalDate
import java.time.MonthDay

/** 生日只存「月-日」（MM-DD），不存年份、不算年紀。 */
object Birthday {

    /** 接受 3/14、03-14、0314、3月14日 這類寫法；不合法回傳 null。 */
    fun parse(raw: String?): MonthDay? {
        val digits = raw?.trim().orEmpty()
        if (digits.isEmpty()) return null
        val parts = Regex("\\d+").findAll(digits).map { it.value }.toList()
        val (m, d) = when {
            parts.size >= 2 -> parts[0].toIntOrNull() to parts[1].toIntOrNull()
            parts.size == 1 && parts[0].length == 4 -> parts[0].take(2).toIntOrNull() to parts[0].drop(2).toIntOrNull()
            else -> return null
        }
        if (m == null || d == null || m !in 1..12) return null
        return runCatching { MonthDay.of(m, d) }.getOrNull()
    }

    /** 存到 Firestore 的字串，例如 03-14。 */
    fun key(md: MonthDay): String = "%02d-%02d".format(md.monthValue, md.dayOfMonth)

    fun label(md: MonthDay): String = "${md.monthValue} 月 ${md.dayOfMonth} 日"

    /** 今年（或明年）的生日那天；2/29 在非閏年算 2/28。 */
    private fun next(md: MonthDay, from: LocalDate): LocalDate {
        val thisYear = md.atYear(from.year)
        return if (thisYear.isBefore(from)) md.atYear(from.year + 1) else thisYear
    }

    /** 距離下一次生日幾天（今天就是 0）。 */
    fun daysUntil(key: String?, today: Long): Int? {
        val md = parse(key) ?: return null
        val from = LocalDate.ofEpochDay(today)
        return (next(md, from).toEpochDay() - today).toInt()
    }

    fun isToday(key: String?, today: Long): Boolean = daysUntil(key, today) == 0

    /** 前一晚提醒：明天生日的好友名字 → 通知內文；沒有就 null。 */
    fun eveNotice(names: List<String>): String? =
        if (names.isEmpty()) null else "明天是 ${names.joinToString("、")} 的生日 🎂 可以先想想要說什麼祝福"

    /** 自己生日當天在「我的」卡片上的一句話。 */
    fun myLine(wishes: Int): String =
        if (wishes > 0) "🎂 生日快樂！今天收到 $wishes 則好友祝福" else "🎂 生日快樂！今天好好犒賞自己"

    /** 好友卡上的一句話：當天或 7 天內才顯示。 */
    fun friendLine(name: String, key: String?, today: Long): String? = when (val d = daysUntil(key, today)) {
        null -> null
        0 -> "🎂 今天是 $name 的生日！"
        1 -> "🎂 明天是 $name 的生日"
        in 2..7 -> "🎂 $name 的生日在 $d 天後"
        else -> null
    }

    /** 小工具名字後的小標記：當天 🎂，1–3 天內 🎁，其他不顯示。 */
    fun widgetMark(key: String?, today: Long): String = when (daysUntil(key, today)) {
        0 -> " 🎂"
        1, 2, 3 -> " 🎁"
        else -> ""
    }
}
