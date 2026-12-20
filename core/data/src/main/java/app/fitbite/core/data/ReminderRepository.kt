package app.fitbite.core.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import app.fitbite.core.domain.ReminderSchedule
import app.fitbite.core.model.MealType
import kotlinx.coroutines.flow.map
import java.time.LocalTime

private val Context.reminderDataStore: DataStore<Preferences> by preferencesDataStore(name = "reminder")

/** 用餐提醒開關。預設關閉，使用者在「我的」打開並同意通知權限後才啟用。 */
interface ReminderRepository {
    val enabled: Flow<Boolean>
    suspend fun setEnabled(enabled: Boolean)

    /** 三餐各自的提醒時間；沒設定的用預設值。 */
    val times: Flow<Map<MealType, LocalTime>>
    suspend fun setTime(meal: MealType, time: LocalTime)

    /** 喝水提醒（9:00～21:00，落後才提醒）。預設關閉。 */
    val waterEnabled: Flow<Boolean>
    suspend fun setWaterEnabled(enabled: Boolean)

    /** 週日晚上的一週回顧通知。預設開啟（沒有通知權限時不會送）。 */
    val weeklyEnabled: Flow<Boolean>
    suspend fun setWeeklyEnabled(enabled: Boolean)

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

    private fun timeKey(meal: MealType) = intPreferencesKey("time_${meal.name}")

    override val times: Flow<Map<MealType, LocalTime>> = dataStore.data.map { prefs ->
        ReminderSchedule.meals.associateWith { meal ->
            prefs[timeKey(meal)]?.let { LocalTime.of(it / 60, it % 60) } ?: ReminderSchedule.defaultTimes.getValue(meal)
        }
    }

    override suspend fun setTime(meal: MealType, time: LocalTime) {
        dataStore.edit { it[timeKey(meal)] = time.hour * 60 + time.minute }
    }

    private val waterKey = booleanPreferencesKey("water_reminder")
    override val waterEnabled: Flow<Boolean> = dataStore.data.map { it[waterKey] ?: false }
    override suspend fun setWaterEnabled(enabled: Boolean) {
        dataStore.edit { it[waterKey] = enabled }
    }

    private val weeklyKey = booleanPreferencesKey("weekly_recap")
    override val weeklyEnabled: Flow<Boolean> = dataStore.data.map { it[weeklyKey] ?: true }
    override suspend fun setWeeklyEnabled(enabled: Boolean) {
        dataStore.edit { it[weeklyKey] = enabled }
    }
}
