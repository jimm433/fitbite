package app.fitbite.core.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.withContext

/** 收藏的食物（食物 id 與常用克數），與飲食紀錄共用 diary.db。 */
interface FavoriteRepository {
    /** 食物 id → 常用克數，最新收藏在前。 */
    val favorites: Flow<Map<String, Double>>

    suspend fun set(foodId: String, grams: Double)
    suspend fun remove(foodId: String)

    companion object {
        @Volatile
        private var instance: FavoriteRepository? = null

        fun getInstance(context: Context): FavoriteRepository =
            instance ?: synchronized(this) {
                instance ?: SqliteFavoriteRepository(DiaryDatabaseHelper.getInstance(context)).also { instance = it }
            }
    }
}

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
internal class SqliteFavoriteRepository(private val helper: DiaryDatabaseHelper) : FavoriteRepository {
    private val version = MutableStateFlow(0)

    override val favorites: Flow<Map<String, Double>> = version
        .mapLatest {
            helper.readableDatabase.rawQuery("SELECT food_id, grams FROM favorite ORDER BY created_at DESC", null)
                .use { c -> buildMap { while (c.moveToNext()) put(c.getString(0), c.getDouble(1)) } }
        }
        .flowOn(Dispatchers.IO)

    override suspend fun set(foodId: String, grams: Double) {
        withContext(Dispatchers.IO) {
            val values = ContentValues().apply {
                put("food_id", foodId)
                put("grams", grams)
                put("created_at", System.currentTimeMillis())
            }
            helper.writableDatabase.insertWithOnConflict("favorite", null, values, SQLiteDatabase.CONFLICT_REPLACE)
        }
        version.value++
    }

    override suspend fun remove(foodId: String) {
        withContext(Dispatchers.IO) {
            helper.writableDatabase.delete("favorite", "food_id = ?", arrayOf(foodId))
        }
        version.value++
    }
}
