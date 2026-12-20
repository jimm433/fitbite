package app.fitbite.core.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import app.fitbite.core.model.Mascot
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.mascotDataStore: DataStore<Preferences> by preferencesDataStore(name = "mascot")

/** 陪伴角色的偏好：選哪一隻、要不要在首頁顯示。 */
data class MascotPreference(val mascot: Mascot = Mascot.KAKA, val visible: Boolean = true)

interface MascotRepository {
    val preference: Flow<MascotPreference>
    suspend fun setMascot(mascot: Mascot)
    suspend fun setVisible(visible: Boolean)

    companion object {
        @Volatile
        private var instance: MascotRepository? = null

        fun getInstance(context: Context): MascotRepository =
            instance ?: synchronized(this) {
                instance ?: DataStoreMascotRepository(context.applicationContext.mascotDataStore).also { instance = it }
            }
    }
}

internal class DataStoreMascotRepository(
    private val dataStore: DataStore<Preferences>,
) : MascotRepository {

    private val mascotKey = stringPreferencesKey("mascot")
    private val visibleKey = booleanPreferencesKey("visible")

    override val preference: Flow<MascotPreference> = dataStore.data.map { prefs ->
        MascotPreference(
            mascot = prefs[mascotKey]?.let { runCatching { Mascot.valueOf(it) }.getOrNull() } ?: Mascot.KAKA,
            visible = prefs[visibleKey] ?: true,
        )
    }

    override suspend fun setMascot(mascot: Mascot) {
        dataStore.edit { it[mascotKey] = mascot.name }
    }

    override suspend fun setVisible(visible: Boolean) {
        dataStore.edit { it[visibleKey] = visible }
    }
}
