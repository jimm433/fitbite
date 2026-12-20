package app.fitbite.core.domain

/** BMI 與健康體重範圍（依國健署成人標準：18.5 ≤ BMI < 24 為健康範圍）。 */
object Bmi {
    const val HEALTHY_MIN = 18.5
    const val HEALTHY_MAX = 24.0
    const val OBESE_MIN = 27.0

    enum class Category(val label: String) {
        UNDER("偏輕"),
        HEALTHY("健康範圍"),
        OVER("稍重"),
        OBESE("偏重"),
    }

    fun value(weightKg: Double, heightCm: Double): Double {
        val m = heightCm / 100
        return weightKg / (m * m)
    }

    fun category(bmi: Double): Category = when {
        bmi < HEALTHY_MIN -> Category.UNDER
        bmi < HEALTHY_MAX -> Category.HEALTHY
        bmi < OBESE_MIN -> Category.OVER
        else -> Category.OBESE
    }

    /** 這個身高的健康體重範圍（kg）。 */
    fun healthyRange(heightCm: Double): ClosedFloatingPointRange<Double> {
        val m = heightCm / 100
        return (HEALTHY_MIN * m * m)..(HEALTHY_MAX * m * m)
    }
}
