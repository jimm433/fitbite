package app.fitbite.core.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import app.fitbite.core.domain.DiaryMath
import app.fitbite.core.model.DiaryEntry
import app.fitbite.core.model.MealType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.withContext

/** 飲食紀錄。只存在本機。 */
interface DiaryRepository {
    /** 某一天的紀錄，資料變動時會重新發送。 */
    fun entriesFor(epochDay: Long): Flow<List<DiaryEntry>>

    /** 全部紀錄（由舊到新），匯出用。 */
    suspend fun all(): List<DiaryEntry>

    /** [fromEpochDay]～[toEpochDay] 的紀錄（由舊到新），一次查完。 */
    suspend fun between(fromEpochDay: Long, toEpochDay: Long): List<DiaryEntry>

    /** 最近記錄過的資料庫食物（每種一筆，最新的那筆），手動輸入的熱量不算。 */
    fun recentFoods(limit: Int = 12): Flow<List<DiaryEntry>>

    /** 最近手動記過的（外食估算、手搖飲、輸入熱量），同名只留最新一筆；沒取名的不算。 */
    fun recentQuick(limit: Int = 12): Flow<List<DiaryEntry>>

    /** [fromEpochDay]～[toEpochDay] 每天的熱量合計，沒有紀錄的日子不會出現。 */
    fun dailyKcal(fromEpochDay: Long, toEpochDay: Long): Flow<Map<Long, Double>>

    /** [sinceEpochDay] 以後有紀錄的日期（epochDay）。 */
    fun loggedDays(sinceEpochDay: Long): Flow<Set<Long>>

    /** 每次新增或刪除後遞增，給小工具等需要知道「有變動」的地方。 */
    val changes: Flow<Int>
    suspend fun add(entry: DiaryEntry): Long
    suspend fun delete(id: Long)
    suspend fun update(entry: DiaryEntry)

    companion object {
        @Volatile
        private var instance: DiaryRepository? = null

        fun getInstance(context: Context): DiaryRepository =
            instance ?: synchronized(this) {
                instance ?: SqliteDiaryRepository(DiaryDatabaseHelper.getInstance(context)).also { instance = it }
            }
    }
}

internal class DiaryDatabaseHelper private constructor(context: Context) :
    SQLiteOpenHelper(context, "diary.db", null, VERSION) {

    companion object {
        const val VERSION = 8

        @Volatile
        private var instance: DiaryDatabaseHelper? = null

        fun getInstance(context: Context): DiaryDatabaseHelper =
            instance ?: synchronized(this) {
                instance ?: DiaryDatabaseHelper(context.applicationContext).also { instance = it }
            }
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE entry (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                epoch_day INTEGER NOT NULL,
                meal_type TEXT NOT NULL,
                food_id TEXT,
                name TEXT NOT NULL,
                grams REAL,
                kcal REAL NOT NULL,
                protein_g REAL,
                carb_g REAL,
                fat_g REAL,
                created_at INTEGER NOT NULL,
                sugar_g REAL,
                fiber_g REAL,
                sodium_mg REAL,
                price INTEGER
            )
            """.trimIndent(),
        )
        db.execSQL("CREATE INDEX entry_day ON entry(epoch_day)")
        createWeightTable(db)
        createWaterTable(db)
        createFavoriteTable(db)
        createTemplateTables(db)
        createBodyMetricTable(db)
        PlannerRepository.TABLES.forEach { db.execSQL(it) }
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // 使用者資料：只做增量遷移，不能直接重建。
        if (oldVersion < 2) createWeightTable(db)
        if (oldVersion < 3) createWaterTable(db)
        if (oldVersion < 4) createFavoriteTable(db)
        if (oldVersion < 5) createTemplateTables(db)
        if (oldVersion < 6) {
            listOf("sugar_g REAL", "fiber_g REAL", "sodium_mg REAL", "price INTEGER").forEach {
                db.execSQL("ALTER TABLE entry ADD COLUMN $it")
            }
            // 更舊的版本剛剛才用新結構建立組合資料表，不用再補欄位。
            if (oldVersion == 5) {
                listOf("sugar_g REAL", "fiber_g REAL", "sodium_mg REAL").forEach {
                    db.execSQL("ALTER TABLE template_item ADD COLUMN $it")
                }
            }
        }
        if (oldVersion < 7) createBodyMetricTable(db)
        if (oldVersion < 8) PlannerRepository.TABLES.forEach { db.execSQL(it) }
    }

    private fun createBodyMetricTable(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS body_metric (epoch_day INTEGER NOT NULL, metric TEXT NOT NULL, " +
                "value REAL NOT NULL, PRIMARY KEY (epoch_day, metric))",
        )
    }

    private fun createFavoriteTable(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS favorite (food_id TEXT PRIMARY KEY, grams REAL NOT NULL, created_at INTEGER NOT NULL)",
        )
    }

    private fun createWaterTable(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS water (epoch_day INTEGER PRIMARY KEY, ml INTEGER NOT NULL)")
    }

    private fun createWeightTable(db: SQLiteDatabase) {
        // 一天一筆，同一天再記會覆蓋。
        db.execSQL("CREATE TABLE IF NOT EXISTS weight (epoch_day INTEGER PRIMARY KEY, kg REAL NOT NULL)")
    }
}

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
internal class SqliteDiaryRepository(private val helper: DiaryDatabaseHelper) : DiaryRepository {

    /** 每次寫入後遞增，讓觀察中的查詢重新執行。 */
    private val version = MutableStateFlow(0)

    override val changes: Flow<Int> = version

    override fun entriesFor(epochDay: Long): Flow<List<DiaryEntry>> = version
        .mapLatest { query(epochDay) }
        .flowOn(Dispatchers.IO)

    override fun loggedDays(sinceEpochDay: Long): Flow<Set<Long>> = version
        .mapLatest {
            helper.readableDatabase.rawQuery(
                "SELECT DISTINCT epoch_day FROM entry WHERE epoch_day >= ?",
                arrayOf(sinceEpochDay.toString()),
            ).use { c -> buildSet { while (c.moveToNext()) add(c.getLong(0)) } }
        }
        .flowOn(Dispatchers.IO)

    override suspend fun all(): List<DiaryEntry> = withContext(Dispatchers.IO) {
        helper.readableDatabase.rawQuery("SELECT * FROM entry ORDER BY epoch_day, created_at", null)
            .use { c -> buildList { while (c.moveToNext()) add(c.toEntry()) } }
    }

    override suspend fun between(fromEpochDay: Long, toEpochDay: Long): List<DiaryEntry> = withContext(Dispatchers.IO) {
        helper.readableDatabase.rawQuery(
            "SELECT * FROM entry WHERE epoch_day BETWEEN ? AND ? ORDER BY epoch_day, created_at",
            arrayOf(fromEpochDay.toString(), toEpochDay.toString()),
        ).use { c -> buildList { while (c.moveToNext()) add(c.toEntry()) } }
    }

    override fun recentFoods(limit: Int): Flow<List<DiaryEntry>> = version
        .mapLatest {
            helper.readableDatabase.rawQuery(
                """
                SELECT e.* FROM entry e
                JOIN (SELECT food_id, MAX(created_at) AS latest FROM entry WHERE food_id IS NOT NULL GROUP BY food_id) r
                  ON e.food_id = r.food_id AND e.created_at = r.latest
                ORDER BY e.created_at DESC
                LIMIT ?
                """.trimIndent(),
                arrayOf(limit.toString()),
            ).use { c -> buildList { while (c.moveToNext()) add(c.toEntry()) } }.distinctBy { it.foodId }
        }
        .flowOn(Dispatchers.IO)

    override fun recentQuick(limit: Int): Flow<List<DiaryEntry>> = version
        .mapLatest {
            helper.readableDatabase.rawQuery(
                """
                SELECT e.* FROM entry e
                JOIN (SELECT name, MAX(created_at) AS latest FROM entry
                      WHERE food_id IS NULL AND name != ? GROUP BY name) r
                  ON e.name = r.name AND e.created_at = r.latest
                WHERE e.food_id IS NULL
                ORDER BY e.created_at DESC
                LIMIT ?
                """.trimIndent(),
                arrayOf(DiaryMath.UNNAMED, limit.toString()),
            ).use { c -> buildList { while (c.moveToNext()) add(c.toEntry()) } }.distinctBy { it.name }
        }
        .flowOn(Dispatchers.IO)

    override fun dailyKcal(fromEpochDay: Long, toEpochDay: Long): Flow<Map<Long, Double>> = version
        .mapLatest {
            helper.readableDatabase.rawQuery(
                "SELECT epoch_day, SUM(kcal) FROM entry WHERE epoch_day BETWEEN ? AND ? GROUP BY epoch_day",
                arrayOf(fromEpochDay.toString(), toEpochDay.toString()),
            ).use { c -> buildMap { while (c.moveToNext()) put(c.getLong(0), c.getDouble(1)) } }
        }
        .flowOn(Dispatchers.IO)

    private fun query(epochDay: Long): List<DiaryEntry> =
        helper.readableDatabase.rawQuery(
            "SELECT * FROM entry WHERE epoch_day = ? ORDER BY created_at",
            arrayOf(epochDay.toString()),
        ).use { c -> buildList { while (c.moveToNext()) add(c.toEntry()) } }

    override suspend fun add(entry: DiaryEntry): Long = withContext(Dispatchers.IO) {
        val values = ContentValues().apply {
            put("epoch_day", entry.epochDay)
            put("meal_type", entry.mealType.name)
            put("food_id", entry.foodId)
            put("name", entry.name)
            put("grams", entry.grams)
            put("kcal", entry.kcal)
            put("protein_g", entry.proteinG)
            put("carb_g", entry.carbG)
            put("fat_g", entry.fatG)
            put("created_at", entry.createdAtMillis)
            put("sugar_g", entry.sugarG)
            put("fiber_g", entry.fiberG)
            put("sodium_mg", entry.sodiumMg)
            put("price", entry.price)
        }
        helper.writableDatabase.insertOrThrow("entry", null, values).also { version.value++ }
    }

    override suspend fun update(entry: DiaryEntry) {
        withContext(Dispatchers.IO) {
            val values = ContentValues().apply {
                put("meal_type", entry.mealType.name)
                put("name", entry.name)
                put("grams", entry.grams)
                put("kcal", entry.kcal)
                put("protein_g", entry.proteinG)
                put("carb_g", entry.carbG)
                put("fat_g", entry.fatG)
                put("sugar_g", entry.sugarG)
                put("fiber_g", entry.fiberG)
                put("sodium_mg", entry.sodiumMg)
                put("price", entry.price)
            }
            helper.writableDatabase.update("entry", values, "id = ?", arrayOf(entry.id.toString()))
        }
        version.value++
    }

    override suspend fun delete(id: Long) {
        withContext(Dispatchers.IO) {
            helper.writableDatabase.delete("entry", "id = ?", arrayOf(id.toString()))
        }
        version.value++
    }

    private fun Cursor.toEntry() = DiaryEntry(
        id = getLong(getColumnIndexOrThrow("id")),
        epochDay = getLong(getColumnIndexOrThrow("epoch_day")),
        mealType = runCatching { MealType.valueOf(getString(getColumnIndexOrThrow("meal_type"))) }
            .getOrDefault(MealType.SNACK),
        foodId = stringOrNull("food_id"),
        name = getString(getColumnIndexOrThrow("name")),
        grams = doubleOrNull("grams"),
        kcal = getDouble(getColumnIndexOrThrow("kcal")),
        proteinG = doubleOrNull("protein_g"),
        carbG = doubleOrNull("carb_g"),
        fatG = doubleOrNull("fat_g"),
        createdAtMillis = getLong(getColumnIndexOrThrow("created_at")),
        sugarG = doubleOrNull("sugar_g"),
        fiberG = doubleOrNull("fiber_g"),
        sodiumMg = doubleOrNull("sodium_mg"),
        price = doubleOrNull("price")?.toInt(),
    )

    private fun Cursor.doubleOrNull(column: String): Double? {
        val i = getColumnIndexOrThrow(column)
        return if (isNull(i)) null else getDouble(i)
    }

    private fun Cursor.stringOrNull(column: String): String? {
        val i = getColumnIndexOrThrow(column)
        return if (isNull(i)) null else getString(i)
    }
}
