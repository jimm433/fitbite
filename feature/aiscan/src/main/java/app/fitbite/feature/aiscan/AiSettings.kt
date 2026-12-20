package app.fitbite.feature.aiscan

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.aiDataStore: DataStore<Preferences> by preferencesDataStore(name = "ai")

/** Gemini API 金鑰與模型，只存在這支手機。 */
class AiSettings(private val context: Context) {
    private val keyPref = stringPreferencesKey("gemini_api_key")
    private val modelPref = stringPreferencesKey("gemini_model")

    val apiKey: Flow<String?> = context.aiDataStore.data.map { it[keyPref]?.takeIf(String::isNotBlank) }
    val model: Flow<String> = context.aiDataStore.data.map { it[modelPref]?.takeIf(String::isNotBlank) ?: DEFAULT_MODEL }

    suspend fun setApiKey(key: String?) {
        context.aiDataStore.edit { if (key.isNullOrBlank()) it.remove(keyPref) else it[keyPref] = key.trim() }
    }

    companion object {
        /** 自動指向最新的 Flash 模型。 */
        const val DEFAULT_MODEL = "gemini-flash-latest"
    }
}
