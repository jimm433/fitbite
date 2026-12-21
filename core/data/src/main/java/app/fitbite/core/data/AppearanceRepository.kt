package app.fitbite.core.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.appearanceDataStore: DataStore<Preferences> by preferencesDataStore(name = "appearance")

/** 外觀：跟隨系統、淺色或深色。 */
enum class ThemeMode(val label: String) {
    SYSTEM("跟隨系統"),
    LIGHT("淺色"),
    DARK("深色"),
}

class AppearanceRepository private constructor(private val dataStore: DataStore<Preferences>) {
    private val key = stringPreferencesKey("theme_mode")

    val themeMode: Flow<ThemeMode> = dataStore.data.map { prefs ->
        ThemeMode.entries.firstOrNull { it.name == prefs[key] } ?: ThemeMode.SYSTEM
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[key] = mode.name }
    }

    private val styleKey = stringPreferencesKey("brand_style")

    /** 介面風格名稱（BrandStyle 的 name）；沒設定時是 null，代表預設的奶油暖調。 */
    val brandStyle: Flow<String?> = dataStore.data.map { it[styleKey] }

    suspend fun setBrandStyle(name: String) {
        dataStore.edit { it[styleKey] = name }
    }

    companion object {
        @Volatile
        private var instance: AppearanceRepository? = null

        fun getInstance(context: Context): AppearanceRepository =
            instance ?: synchronized(this) {
                instance ?: AppearanceRepository(context.applicationContext.appearanceDataStore).also { instance = it }
            }
    }
}
