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

/** 體重以外的身體數字，一天一筆。 */
enum class BodyMetric(val labelZh: String, val unit: String, val range: ClosedFloatingPointRange<Double>) {
    BODY_FAT("體脂率", "%", 3.0..70.0),
    WAIST("腰圍", "cm", 40.0..200.0),
}

data class BodyMetricEntry(val epochDay: Long, val metric: BodyMetric, val value: Double)

/** 體脂與腰圍紀錄，存在 diary.db。 */
class BodyMetricRepository private constructor(private val helper: DiaryDatabaseHelper) {
    private val version = MutableStateFlow(0)

    /** 由舊到新。 */
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    fun history(sinceEpochDay: Long): Flow<List<BodyMetricEntry>> = version
        .mapLatest {
            helper.readableDatabase.rawQuery(
                "SELECT epoch_day, metric, value FROM body_metric WHERE epoch_day >= ? ORDER BY epoch_day",
                arrayOf(sinceEpochDay.toString()),
            ).use { c ->
                buildList {
                    while (c.moveToNext()) {
                        val metric = BodyMetric.entries.firstOrNull { it.name == c.getString(1) } ?: continue
                        add(BodyMetricEntry(c.getLong(0), metric, c.getDouble(2)))
                    }
                }
            }
        }
        .flowOn(Dispatchers.IO)

    suspend fun record(epochDay: Long, metric: BodyMetric, value: Double) {
        withContext(Dispatchers.IO) {
            val values = ContentValues().apply {
                put("epoch_day", epochDay)
                put("metric", metric.name)
                put("value", value)
            }
            helper.writableDatabase.insertWithOnConflict("body_metric", null, values, SQLiteDatabase.CONFLICT_REPLACE)
        }
        version.value++
    }

    suspend fun delete(entry: BodyMetricEntry) {
        withContext(Dispatchers.IO) {
            helper.writableDatabase.delete(
                "body_metric",
                "epoch_day = ? AND metric = ?",
                arrayOf(entry.epochDay.toString(), entry.metric.name),
            )
        }
        version.value++
    }

    companion object {
        @Volatile
        private var instance: BodyMetricRepository? = null

        fun getInstance(context: Context): BodyMetricRepository =
            instance ?: synchronized(this) {
                instance ?: BodyMetricRepository(DiaryDatabaseHelper.getInstance(context)).also { instance = it }
            }
    }
}
