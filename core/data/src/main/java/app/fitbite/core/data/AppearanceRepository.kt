package app.fitbite.core.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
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

    // 換成 v2：介面重做後，大家都先看到新的預設風格。
    private val styleKey = stringPreferencesKey("brand_style_v2")

    /** 介面風格名稱（BrandStyle 的 name）；沒設定時是 null，代表預設風格。 */
    val brandStyle: Flow<String?> = dataStore.data.map { it[styleKey] }

    suspend fun setBrandStyle(name: String) {
        dataStore.edit { it[styleKey] = name }
    }

    private val pixelPetKey = booleanPreferencesKey("pixel_pet")

    /** 首頁寵物機裡的夥伴：預設是像素小動物，關掉就是原本的毛絨樣子。 */
    val pixelPet: Flow<Boolean> = dataStore.data.map { it[pixelPetKey] ?: true }

    suspend fun setPixelPet(on: Boolean) {
        dataStore.edit { it[pixelPetKey] = on }
    }

    private val widgetPrivacyKey = booleanPreferencesKey("widget_privacy")

    /** 桌面小工具不顯示熱量數字，別人看到手機也不會知道。 */
    val widgetPrivacy: Flow<Boolean> = dataStore.data.map { it[widgetPrivacyKey] ?: false }

    suspend fun setWidgetPrivacy(on: Boolean) {
        dataStore.edit { it[widgetPrivacyKey] = on }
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
