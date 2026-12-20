package app.fitbite.core.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.reminderDataStore: DataStore<Preferences> by preferencesDataStore(name = "reminder")

/** 用餐提醒開關。預設關閉，使用者在「我的」打開並同意通知權限後才啟用。 */
interface ReminderRepository {
    val enabled: Flow<Boolean>
    suspend fun setEnabled(enabled: Boolean)

    companion object {
        @Volatile
        private var instance: ReminderRepository? = null

        fun getInstance(context: Context): ReminderRepository =
            instance ?: synchronized(this) {
                instance ?: DataStoreReminderRepository(context.applicationContext.reminderDataStore)
                    .also { instance = it }
            }
    }
}

internal class DataStoreReminderRepository(private val dataStore: DataStore<Preferences>) : ReminderRepository {
    private val key = booleanPreferencesKey("meal_reminder")
    override val enabled: Flow<Boolean> = dataStore.data.map { it[key] ?: false }
    override suspend fun setEnabled(enabled: Boolean) {
        dataStore.edit { it[key] = enabled }
    }
}
