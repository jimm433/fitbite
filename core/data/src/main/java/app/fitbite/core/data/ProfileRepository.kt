package app.fitbite.core.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import app.fitbite.core.model.ActivityLevel
import app.fitbite.core.model.GoalType
import app.fitbite.core.model.ProfileSettings
import app.fitbite.core.model.Sex
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

private val Context.profileDataStore: DataStore<Preferences> by preferencesDataStore(name = "profile")

/** 個人資料存取。資料只存在本機。 */
interface ProfileRepository {
    /** 尚未完成引導時為 null。 */
    val profile: Flow<ProfileSettings?>
    suspend fun save(settings: ProfileSettings)
    suspend fun clear()

    companion object {
        @Volatile
        private var instance: ProfileRepository? = null

        fun getInstance(context: Context): ProfileRepository =
            instance ?: synchronized(this) {
                instance ?: DataStoreProfileRepository(
                    context.applicationContext.profileDataStore,
                    RoutineStore.getInstance(context),
                ).also { instance = it }
            }
    }
}

internal class DataStoreProfileRepository(
    private val dataStore: DataStore<Preferences>,
    routine: RoutineStore,
) : ProfileRepository {

    private object Keys {
        val SEX = stringPreferencesKey("sex")
        val BIRTH_YEAR = intPreferencesKey("birth_year")
        val HEIGHT_CM = doublePreferencesKey("height_cm")
        val WEIGHT_KG = doublePreferencesKey("weight_kg")
        val ACTIVITY = stringPreferencesKey("activity_level")
        val GOAL = stringPreferencesKey("goal_type")
        val RESTRICTED = booleanPreferencesKey("weight_goal_restricted")
        val KCAL_OFFSET = intPreferencesKey("kcal_offset")
    }

    // 旅行開始或結束時重送一次，讓每日目標跟著重算。
    override val profile: Flow<ProfileSettings?> = combine(dataStore.data, routine.state) { prefs, _ -> prefs }.map { prefs ->
        val sex = prefs[Keys.SEX]?.let { runCatching { Sex.valueOf(it) }.getOrNull() } ?: return@map null
        ProfileSettings(
            sex = sex,
            birthYear = prefs[Keys.BIRTH_YEAR] ?: return@map null,
            heightCm = prefs[Keys.HEIGHT_CM] ?: return@map null,
            weightKg = prefs[Keys.WEIGHT_KG] ?: return@map null,
            activityLevel = prefs[Keys.ACTIVITY]?.let { runCatching { ActivityLevel.valueOf(it) }.getOrNull() }
                ?: ActivityLevel.LIGHT,
            goalType = prefs[Keys.GOAL]?.let { runCatching { GoalType.valueOf(it) }.getOrNull() } ?: GoalType.LOSE,
            weightGoalRestricted = prefs[Keys.RESTRICTED] ?: false,
            kcalOffset = prefs[Keys.KCAL_OFFSET] ?: 0,
        )
    }

    override suspend fun save(settings: ProfileSettings) {
        dataStore.edit { prefs ->
            prefs[Keys.SEX] = settings.sex.name
            prefs[Keys.BIRTH_YEAR] = settings.birthYear
            prefs[Keys.HEIGHT_CM] = settings.heightCm
            prefs[Keys.WEIGHT_KG] = settings.weightKg
            prefs[Keys.ACTIVITY] = settings.activityLevel.name
            prefs[Keys.GOAL] = settings.goalType.name
            prefs[Keys.RESTRICTED] = settings.weightGoalRestricted
            prefs[Keys.KCAL_OFFSET] = settings.kcalOffset
        }
    }

    override suspend fun clear() {
        dataStore.edit { it.clear() }
    }
}
