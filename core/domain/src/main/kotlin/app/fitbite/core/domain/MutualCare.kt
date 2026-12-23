package app.fitbite.core.domain

/** 我們的小檔案：最近 7 天有幾天是你們互相關心（同一天你送了、對方也送了）。 */
object MutualCare {
    fun days(sent: Set<Long>, received: Set<Long>, today: Long): Int =
        ((today - 6)..today).count { it in sent && it in received }

    fun line(sent: Set<Long>, received: Set<Long>, today: Long): String? =
        days(sent, received, today).takeIf { it > 0 }?.let {
            if (it == 7) "💞 這 7 天你們每天都互相關心" else "💞 這 7 天你們有 $it 天互相關心"
        }
}
