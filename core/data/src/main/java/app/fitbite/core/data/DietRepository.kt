package app.fitbite.core.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import app.fitbite.core.model.DietPrefs
import app.fitbite.core.model.DietType
import app.fitbite.core.model.FoodTag
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dietDataStore: DataStore<Preferences> by preferencesDataStore(name = "diet")

/** 過敏原、飲食型態與不喜歡的食物，只存在這支手機。 */
class DietRepository private constructor(private val dataStore: DataStore<Preferences>) {
    private val typeKey = stringPreferencesKey("type")
    private val avoidKey = stringPreferencesKey("avoid")
    private val dislikesKey = stringPreferencesKey("dislikes")

    val prefs: Flow<DietPrefs> = dataStore.data.map { p ->
        DietPrefs(
            type = DietType.entries.firstOrNull { it.name == p[typeKey] } ?: DietType.ANY,
            avoid = FoodTag.parse(p[avoidKey]),
            dislikes = p[dislikesKey].orEmpty().split('\n').filter { it.isNotBlank() },
        )
    }

    suspend fun save(value: DietPrefs) {
        dataStore.edit {
            it[typeKey] = value.type.name
            it[avoidKey] = FoodTag.format(value.avoid)
            it[dislikesKey] = value.dislikes.joinToString("\n")
        }
    }

    companion object {
        @Volatile
        private var instance: DietRepository? = null

        fun getInstance(context: Context): DietRepository =
            instance ?: synchronized(this) {
                instance ?: DietRepository(context.applicationContext.dietDataStore).also { instance = it }
            }
    }
}
