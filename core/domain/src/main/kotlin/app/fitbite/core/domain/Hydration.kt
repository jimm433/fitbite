package app.fitbite.core.domain

import kotlin.math.roundToInt

/** 每日喝水目標：體重 × 30 ml，取 50 的倍數，限制在 1500～4000 ml。 */
object Hydration {
    const val CUP_ML = 250

    fun goalMl(weightKg: Double): Int = ((weightKg * 30 / 50).roundToInt() * 50).coerceIn(1500, 4000)
}
