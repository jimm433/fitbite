package app.fitbite.core.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** App 鎖開關。不放進備份：換手機後要自己重新打開。 */
class AppLockStore private constructor(context: Context) {
    private val prefs = context.getSharedPreferences("app_lock", Context.MODE_PRIVATE)
    private val _enabled = MutableStateFlow(prefs.getBoolean("enabled", false))
    val enabled: StateFlow<Boolean> = _enabled.asStateFlow()

    fun setEnabled(on: Boolean) {
        prefs.edit().putBoolean("enabled", on).apply()
        _enabled.value = on
    }

    companion object {
        @Volatile
        private var instance: AppLockStore? = null

        fun getInstance(context: Context): AppLockStore =
            instance ?: synchronized(this) { instance ?: AppLockStore(context.applicationContext).also { instance = it } }
    }
}
