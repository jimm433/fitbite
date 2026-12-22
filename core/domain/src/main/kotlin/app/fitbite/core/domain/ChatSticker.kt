package app.fitbite.core.domain

import app.fitbite.core.model.Mascot
import app.fitbite.core.model.MascotAction

/**
 * 聊天貼圖：用自己的夥伴動畫當貼圖。存成一行普通文字，舊版 App 也看得懂。
 */
object ChatSticker {
    data class Sticker(val mascot: Mascot, val action: MascotAction) {
        val label: String get() = "${mascot.nameZh}${action.labelZh}"
    }

    /** 可以選的動作（不含戴皇冠這種獎勵用的）。 */
    val choices = listOf(
        MascotAction.WAVE,
        MascotAction.CHEER,
        MascotAction.MEAL,
        MascotAction.WATER,
        MascotAction.WALK,
        MascotAction.SLEEP,
        MascotAction.FRUIT,
    )

    private val pattern = Regex("^〔貼圖:([A-Z_]+):([A-Z_]+)〕$")

    fun encode(mascot: Mascot, action: MascotAction): String = "〔貼圖:${action.name}:${mascot.name}〕"

    fun parse(text: String): Sticker? {
        val m = pattern.matchEntire(text.trim()) ?: return null
        val action = MascotAction.entries.firstOrNull { it.name == m.groupValues[1] } ?: return null
        val mascot = Mascot.entries.firstOrNull { it.name == m.groupValues[2] } ?: return null
        return Sticker(mascot, action)
    }

    /** 通知與預覽用的文字。 */
    fun preview(text: String): String = parse(text)?.let { "傳了貼圖：${it.label}" } ?: text
}
