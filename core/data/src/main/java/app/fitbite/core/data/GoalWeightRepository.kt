package app.fitbite.core.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.goalWeightDataStore: DataStore<Preferences> by preferencesDataStore(name = "goal_weight")

/** 目標體重與設定當下的體重（用來算進度）。 */
data class WeightGoal(val goalKg: Double, val startKg: Double)

class GoalWeightRepository private constructor(private val dataStore: DataStore<Preferences>) {
    private val goalKey = doublePreferencesKey("goal_kg")
    private val startKey = doublePreferencesKey("start_kg")

    val goal: Flow<WeightGoal?> = dataStore.data.map { prefs ->
        val goal = prefs[goalKey] ?: return@map null
        WeightGoal(goal, prefs[startKey] ?: goal)
    }

    suspend fun set(goalKg: Double, startKg: Double) {
        dataStore.edit {
            it[goalKey] = goalKg
            it[startKey] = startKg
        }
    }

    suspend fun clear() {
        dataStore.edit {
            it.remove(goalKey)
            it.remove(startKey)
        }
    }

    companion object {
        @Volatile
        private var instance: GoalWeightRepository? = null

        fun getInstance(context: Context): GoalWeightRepository =
            instance ?: synchronized(this) {
                instance ?: GoalWeightRepository(context.applicationContext.goalWeightDataStore).also { instance = it }
            }
    }
}
