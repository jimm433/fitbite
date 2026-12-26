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

/** 每天喝水量（ml），與飲食紀錄共用 diary.db。 */
interface WaterRepository {
    fun mlFor(epochDay: Long): Flow<Int>

    /** [fromEpochDay]～[toEpochDay] 每天的喝水量，沒記的日子不會出現。 */
    fun range(fromEpochDay: Long, toEpochDay: Long): Flow<Map<Long, Int>>

    /** 每次寫入後遞增，給小工具知道「有變動」。 */
    val changes: Flow<Int>

    /** 加上（或減去）[deltaMl]，不會低於 0。 */
    suspend fun add(epochDay: Long, deltaMl: Int)

    companion object {
        @Volatile
        private var instance: WaterRepository? = null

        fun getInstance(context: Context): WaterRepository =
            instance ?: synchronized(this) {
                instance ?: SqliteWaterRepository(DiaryDatabaseHelper.getInstance(context)).also { instance = it }
            }
    }
}

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
internal class SqliteWaterRepository(private val helper: DiaryDatabaseHelper) : WaterRepository {
    private val version = MutableStateFlow(0)

    override val changes: Flow<Int> = version

    override fun mlFor(epochDay: Long): Flow<Int> = version
        .mapLatest {
            helper.readableDatabase.rawQuery("SELECT ml FROM water WHERE epoch_day = ?", arrayOf(epochDay.toString()))
                .use { c -> if (c.moveToFirst()) c.getInt(0) else 0 }
        }
        .flowOn(Dispatchers.IO)

    override fun range(fromEpochDay: Long, toEpochDay: Long): Flow<Map<Long, Int>> = version
        .mapLatest {
            helper.readableDatabase.rawQuery(
                "SELECT epoch_day, ml FROM water WHERE epoch_day BETWEEN ? AND ?",
                arrayOf(fromEpochDay.toString(), toEpochDay.toString()),
            ).use { c -> buildMap { while (c.moveToNext()) put(c.getLong(0), c.getInt(1)) } }
        }
        .flowOn(Dispatchers.IO)

    override suspend fun add(epochDay: Long, deltaMl: Int) {
        withContext(Dispatchers.IO) {
            // Android 9 的 SQLite 不支援 UPSERT，用交易讀後寫。
            val db = helper.writableDatabase
            db.beginTransaction()
            try {
                val current = db.rawQuery("SELECT ml FROM water WHERE epoch_day = ?", arrayOf(epochDay.toString()))
                    .use { c -> if (c.moveToFirst()) c.getInt(0) else 0 }
                val values = ContentValues().apply {
                    put("epoch_day", epochDay)
                    put("ml", (current + deltaMl).coerceAtLeast(0))
                }
                db.insertWithOnConflict("water", null, values, SQLiteDatabase.CONFLICT_REPLACE)
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        }
        version.value++
    }
}
