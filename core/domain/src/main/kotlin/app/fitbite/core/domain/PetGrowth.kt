package app.fitbite.core.domain

/**
 * 夥伴成長：只看「有記錄的天數」累積升級，不看吃多吃少，
 * 避免為了升級而少吃。斷掉也不會降級。
 */
object PetGrowth {
    /** 升到第 n+1 級需要的累積記錄天數（第 1 級從 0 天開始）。 */
    private val THRESHOLDS = listOf(0, 3, 7, 14, 30, 60, 100, 180, 270, 365)

    data class Level(
        val level: Int,
        /** 這一級已經累積的天數。 */
        val progressDays: Int,
        /** 這一級總共要幾天才升級；已滿級時為 null。 */
        val levelSpanDays: Int?,
    ) {
        val isMax: Boolean get() = levelSpanDays == null
        val daysToNext: Int? get() = levelSpanDays?.let { it - progressDays }
        val fraction: Float get() = levelSpanDays?.let { progressDays.toFloat() / it } ?: 1f
    }

    val maxLevel: Int get() = THRESHOLDS.size

    fun of(totalLoggedDays: Int): Level {
        val days = totalLoggedDays.coerceAtLeast(0)
        val index = THRESHOLDS.indexOfLast { days >= it }
        val start = THRESHOLDS[index]
        val next = THRESHOLDS.getOrNull(index + 1)
        return Level(
            level = index + 1,
            progressDays = days - start,
            levelSpanDays = next?.let { it - start },
        )
    }
}
