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

/** 一天的體重。 */
data class WeighIn(val epochDay: Long, val kg: Double)

/** 體重紀錄，與飲食紀錄共用 diary.db。 */
interface WeightRepository {
    /** 由舊到新。 */
    fun history(sinceEpochDay: Long): Flow<List<WeighIn>>
    suspend fun record(epochDay: Long, kg: Double)
    suspend fun delete(epochDay: Long)

    companion object {
        @Volatile
        private var instance: WeightRepository? = null

        fun getInstance(context: Context): WeightRepository =
            instance ?: synchronized(this) {
                instance ?: SqliteWeightRepository(DiaryDatabaseHelper.getInstance(context)).also { instance = it }
            }
    }
}

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
internal class SqliteWeightRepository(private val helper: DiaryDatabaseHelper) : WeightRepository {
    private val version = MutableStateFlow(0)

    override fun history(sinceEpochDay: Long): Flow<List<WeighIn>> = version
        .mapLatest {
            helper.readableDatabase.rawQuery(
                "SELECT epoch_day, kg FROM weight WHERE epoch_day >= ? ORDER BY epoch_day",
                arrayOf(sinceEpochDay.toString()),
            ).use { c -> buildList { while (c.moveToNext()) add(WeighIn(c.getLong(0), c.getDouble(1))) } }
        }
        .flowOn(Dispatchers.IO)

    override suspend fun record(epochDay: Long, kg: Double) {
        withContext(Dispatchers.IO) {
            val values = ContentValues().apply {
                put("epoch_day", epochDay)
                put("kg", kg)
            }
            helper.writableDatabase.insertWithOnConflict("weight", null, values, SQLiteDatabase.CONFLICT_REPLACE)
        }
        version.value++
    }

    override suspend fun delete(epochDay: Long) {
        withContext(Dispatchers.IO) {
            helper.writableDatabase.delete("weight", "epoch_day = ?", arrayOf(epochDay.toString()))
        }
        version.value++
    }
}
