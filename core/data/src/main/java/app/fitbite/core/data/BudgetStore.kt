package app.fitbite.core.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** 每天的飲食預算（元），沒設定是 null。 */
class BudgetStore private constructor(context: Context) {
    private val prefs = context.getSharedPreferences("food_budget", Context.MODE_PRIVATE)
    private val _daily = MutableStateFlow(prefs.getInt(KEY, 0).takeIf { it > 0 })
    val daily: StateFlow<Int?> = _daily.asStateFlow()

    fun setDaily(amount: Int?) {
        prefs.edit().putInt(KEY, amount ?: 0).apply()
        _daily.value = amount?.takeIf { it > 0 }
    }

    companion object {
        private const val KEY = "daily"

        @Volatile
        private var instance: BudgetStore? = null

        fun getInstance(context: Context): BudgetStore =
            instance ?: synchronized(this) { instance ?: BudgetStore(context.applicationContext).also { instance = it } }
    }
}
