package app.fitbite.core.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import app.fitbite.core.domain.FoodSearchTerms
import app.fitbite.core.domain.FuzzyFood
import app.fitbite.core.model.Food
import app.fitbite.core.model.FoodSource
import app.fitbite.core.model.FoodTag
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** 食物搜尋。資料來自 App 內建的食藥署資料與常見外食估算值，存在本機 SQLite，離線可用。 */
interface FoodRepository {
    suspend fun search(query: String, limit: Int = 50): List<Food>

    /** 打錯字時找最像的食物，一般搜尋沒有結果才用。 */
    suspend fun similar(query: String): List<Food> = emptyList()

    /** 新增自訂食物（營養素以每 100 g 存），回傳存好的食物。 */
    suspend fun addCustom(food: Food): Food

    /** 存下掃條碼查到的食物（id 固定，同一個條碼再掃會覆蓋），之後離線也找得到。 */
    suspend fun saveScanned(food: Food): Food

    /** 依 id 取出多筆食物，找不到的略過。 */
    suspend fun getByIds(ids: List<String>): List<Food>

    /** 使用者自己新增的食物，新的在前。 */
    suspend fun customFoods(): List<Food>

    /** 內建的常見外食（有一般份量），下一餐外食推薦用。 */
    suspend fun commonFoods(): List<Food> = emptyList()

    /** 刪除自訂食物（內建資料不能刪）。已記錄的紀錄不受影響。 */
    suspend fun deleteCustom(id: String)

    companion object {
        @Volatile
        private var instance: FoodRepository? = null

        fun getInstance(context: Context): FoodRepository =
            instance ?: synchronized(this) {
                instance ?: SqliteFoodRepository(FoodDatabaseHelper(context.applicationContext)).also { instance = it }
            }
    }
}

/**
 * 食物資料庫。版本號跟著內建資料走：更新 foods_tfda.csv 或 foods_common.csv 時遞增 [DATA_VERSION]，
 * App 啟動後會重建資料表並重新匯入。
 */
internal class FoodDatabaseHelper(private val context: Context) :
    SQLiteOpenHelper(context, "foods.db", null, DATA_VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE food (
                id TEXT PRIMARY KEY,
                name_zh TEXT NOT NULL,
                alias TEXT NOT NULL,
                name_en TEXT NOT NULL,
                category TEXT NOT NULL,
                kcal REAL NOT NULL,
                protein_g REAL,
                fat_g REAL,
                carb_g REAL,
                sugar_g REAL,
                fiber_g REAL,
                sodium_mg REAL,
                source TEXT NOT NULL,
                serving_g REAL,
                serving_unit TEXT,
                tags TEXT
            )
            """.trimIndent(),
        )
        importAssets(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 3) {
            db.execSQL("ALTER TABLE food ADD COLUMN serving_g REAL")
            db.execSQL("ALTER TABLE food ADD COLUMN serving_unit TEXT")
        }
        if (oldVersion < 4) db.execSQL("ALTER TABLE food ADD COLUMN tags TEXT")
        // 只重新匯入內建資料，保留使用者自訂食物（source = USER）。
        db.execSQL("DELETE FROM food WHERE source != '${FoodSource.USER.name}'")
        importAssets(db)
    }

    private fun importAssets(db: SQLiteDatabase) {
        importTfda(db)
        importCommon(db)
    }

    /**
     * 常見外食：CSV 裡的營養素是「一份」的量（方便核對），匯入時換算成每 100 g，
     * 並記下一份幾公克與單位。
     */
    private fun importCommon(db: SQLiteDatabase) {
        db.beginTransaction()
        try {
            context.assets.open(COMMON_ASSET).bufferedReader(Charsets.UTF_8).useLines { lines ->
                var header: List<String>? = null
                lines.forEach { line ->
                    if (line.isBlank()) return@forEach
                    val fields = CsvParser.parseLine(line)
                    if (header == null) {
                        header = fields
                        return@forEach
                    }
                    val row = header.zip(fields).toMap()
                    val serving = row["serving_g"]?.toDoubleOrNull()?.takeIf { it > 0 } ?: return@forEach
                    val kcal = row["kcal"]?.toDoubleOrNull() ?: return@forEach
                    val per100 = 100.0 / serving
                    val values = ContentValues().apply {
                        put("id", row["id"].orEmpty())
                        put("name_zh", row["name_zh"].orEmpty())
                        put("alias", row["alias"].orEmpty())
                        put("name_en", "")
                        put("category", row["category"].orEmpty())
                        put("kcal", kcal * per100)
                        putScaled("protein_g", row["protein_g"], per100)
                        putScaled("fat_g", row["fat_g"], per100)
                        putScaled("carb_g", row["carb_g"], per100)
                        putScaled("sugar_g", row["sugar_g"], per100)
                        putScaled("fiber_g", row["fiber_g"], per100)
                        putScaled("sodium_mg", row["sodium_mg"], per100)
                        put("source", FoodSource.COMMON.name)
                        put("tags", row["tags"].orEmpty())
                        put("serving_g", serving)
                        put("serving_unit", row["unit"].orEmpty())
                    }
                    db.insertWithOnConflict("food", null, values, SQLiteDatabase.CONFLICT_REPLACE)
                }
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    private fun ContentValues.putScaled(key: String, text: String?, factor: Double) {
        val value = text?.toDoubleOrNull()
        if (value == null) putNull(key) else put(key, value * factor)
    }

    private fun importTfda(db: SQLiteDatabase) {
        db.beginTransaction()
        try {
            context.assets.open(ASSET_NAME).bufferedReader(Charsets.UTF_8).useLines { lines ->
                var header: List<String>? = null
                lines.forEach { line ->
                    if (line.isBlank()) return@forEach
                    val fields = CsvParser.parseLine(line)
                    if (header == null) {
                        header = fields
                        return@forEach
                    }
                    val row = header.zip(fields).toMap()
                    val kcal = row["kcal"]?.toDoubleOrNull() ?: return@forEach
                    val values = ContentValues().apply {
                        put("id", row["id"].orEmpty())
                        put("name_zh", row["name_zh"].orEmpty())
                        put("alias", row["alias"].orEmpty())
                        put("name_en", row["name_en"].orEmpty())
                        put("category", row["category"].orEmpty())
                        put("kcal", kcal)
                        putNullable("protein_g", row["protein_g"])
                        putNullable("fat_g", row["fat_g"])
                        putNullable("carb_g", row["carb_g"])
                        putNullable("sugar_g", row["sugar_g"])
                        putNullable("fiber_g", row["fiber_g"])
                        putNullable("sodium_mg", row["sodium_mg"])
                        put("source", FoodSource.TFDA.name)
                    }
                    db.insertWithOnConflict("food", null, values, SQLiteDatabase.CONFLICT_REPLACE)
                }
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    private fun ContentValues.putNullable(key: String, text: String?) {
        val value = text?.toDoubleOrNull()
        if (value == null) putNull(key) else put(key, value)
    }

    companion object {
        const val ASSET_NAME = "foods_tfda.csv"
        const val COMMON_ASSET = "foods_common.csv"
        const val DATA_VERSION = 4
    }
}

internal class SqliteFoodRepository(private val helper: FoodDatabaseHelper) : FoodRepository {

    override suspend fun search(query: String, limit: Int): List<Food> = withContext(Dispatchers.IO) {
        val q = FoodQuery.normalize(query)
        if (q.isEmpty()) return@withContext emptyList()
        // 空白分開的每個關鍵字都要符合；每個關鍵字可用任一同義詞比對。
        val terms = FoodSearchTerms.expand(q)
        if (terms.isEmpty()) return@withContext emptyList()
        val where = terms.joinToString(" AND ") { variants ->
            variants.joinToString(" OR ", prefix = "(", postfix = ")") {
                "name_zh LIKE ? ESCAPE '\\' OR alias LIKE ? ESCAPE '\\' OR name_en LIKE ? ESCAPE '\\'"
            }
        }
        val whereArgs = terms.flatMap { variants ->
            variants.flatMap { v -> List(3) { "%${FoodQuery.escapeLike(v)}%" } }
        }
        // 排序用第一個關鍵字（含同義詞的第一個，即原詞）：
        // 名稱完全相同 > 名稱開頭相同 > 名稱包含 > 俗名或英文名包含；同級以名稱長度短者優先。
        val first = terms.first().first()
        val like = "%${FoodQuery.escapeLike(first)}%"
        val prefix = "${FoodQuery.escapeLike(first)}%"
        val sql = """
            SELECT * FROM food
            WHERE $where
            ORDER BY
                CASE
                    WHEN name_zh = ? THEN 0
                    WHEN name_zh LIKE ? ESCAPE '\' THEN 1
                    WHEN name_zh LIKE ? ESCAPE '\' THEN 2
                    ELSE 3
                END,
                CASE source WHEN 'USER' THEN 0 WHEN 'COMMON' THEN 1 ELSE 2 END,
                length(name_zh)
            LIMIT ?
        """.trimIndent()
        val args = whereArgs + listOf(q, prefix, like, limit.toString())
        helper.readableDatabase.rawQuery(sql, args.toTypedArray()).use { c ->
            buildList { while (c.moveToNext()) add(c.toFood()) }
        }
    }

    override suspend fun similar(query: String): List<Food> = withContext(Dispatchers.IO) {
        val q = FoodQuery.normalize(query)
        if (q.length < 2) return@withContext emptyList()
        val names = helper.readableDatabase.rawQuery("SELECT id, name_zh, alias FROM food", null).use { c ->
            buildList { while (c.moveToNext()) add(Triple(c.getString(0), c.getString(1), c.getString(2))) }
        }
        val ids = FuzzyFood.best(q, names) { (_, name, alias) -> listOf(name) + alias.split(',', '、', '，', ';') }.map { it.first }
        val byId = getByIds(ids).associateBy { it.id }
        ids.mapNotNull { byId[it] }
    }

    override suspend fun addCustom(food: Food): Food = withContext(Dispatchers.IO) {
        val saved = food.copy(id = "U" + System.currentTimeMillis(), source = FoodSource.USER)
        val values = ContentValues().apply {
            put("id", saved.id)
            put("name_zh", saved.nameZh)
            put("alias", saved.alias)
            put("name_en", saved.nameEn)
            put("category", saved.category)
            put("kcal", saved.kcalPer100g)
            put("protein_g", saved.proteinG)
            put("fat_g", saved.fatG)
            put("carb_g", saved.carbG)
            put("sugar_g", saved.sugarG)
            put("fiber_g", saved.fiberG)
            put("sodium_mg", saved.sodiumMg)
            put("source", saved.source.name)
        }
        helper.writableDatabase.insertOrThrow("food", null, values)
        saved
    }

    override suspend fun saveScanned(food: Food): Food = withContext(Dispatchers.IO) {
        val saved = food.copy(source = FoodSource.USER)
        val values = ContentValues().apply {
            put("id", saved.id)
            put("name_zh", saved.nameZh)
            put("alias", saved.alias)
            put("name_en", saved.nameEn)
            put("category", saved.category)
            put("kcal", saved.kcalPer100g)
            put("protein_g", saved.proteinG)
            put("fat_g", saved.fatG)
            put("carb_g", saved.carbG)
            put("sugar_g", saved.sugarG)
            put("fiber_g", saved.fiberG)
            put("sodium_mg", saved.sodiumMg)
            put("source", saved.source.name)
            put("serving_g", saved.servingG)
            put("serving_unit", saved.servingUnit)
        }
        helper.writableDatabase.insertWithOnConflict("food", null, values, SQLiteDatabase.CONFLICT_REPLACE)
        saved
    }

    override suspend fun commonFoods(): List<Food> = withContext(Dispatchers.IO) {
        helper.readableDatabase.rawQuery("SELECT * FROM food WHERE source = 'COMMON'", null).use { c ->
            buildList { while (c.moveToNext()) add(c.toFood()) }
        }
    }

    override suspend fun customFoods(): List<Food> = withContext(Dispatchers.IO) {
        helper.readableDatabase.rawQuery("SELECT * FROM food WHERE source = 'USER' ORDER BY id DESC", null).use { c ->
            buildList { while (c.moveToNext()) add(c.toFood()) }
        }
    }

    override suspend fun deleteCustom(id: String) {
        withContext(Dispatchers.IO) {
            helper.writableDatabase.delete("food", "id = ? AND source = 'USER'", arrayOf(id))
        }
    }

    override suspend fun getByIds(ids: List<String>): List<Food> = withContext(Dispatchers.IO) {
        if (ids.isEmpty()) return@withContext emptyList()
        val placeholders = ids.joinToString(",") { "?" }
        helper.readableDatabase.rawQuery("SELECT * FROM food WHERE id IN ($placeholders)", ids.toTypedArray()).use { c ->
            buildList { while (c.moveToNext()) add(c.toFood()) }
        }
    }

    private fun Cursor.toFood() = Food(
        id = getString(getColumnIndexOrThrow("id")),
        nameZh = getString(getColumnIndexOrThrow("name_zh")),
        alias = getString(getColumnIndexOrThrow("alias")),
        nameEn = getString(getColumnIndexOrThrow("name_en")),
        category = getString(getColumnIndexOrThrow("category")),
        kcalPer100g = getDouble(getColumnIndexOrThrow("kcal")),
        proteinG = doubleOrNull("protein_g"),
        fatG = doubleOrNull("fat_g"),
        carbG = doubleOrNull("carb_g"),
        sugarG = doubleOrNull("sugar_g"),
        fiberG = doubleOrNull("fiber_g"),
        sodiumMg = doubleOrNull("sodium_mg"),
        source = FoodSource.valueOf(getString(getColumnIndexOrThrow("source"))),
        servingG = doubleOrNull("serving_g"),
        servingUnit = getColumnIndex("serving_unit").takeIf { it >= 0 && !isNull(it) }?.let { getString(it) },
        tags = FoodTag.parse(getColumnIndex("tags").takeIf { it >= 0 && !isNull(it) }?.let { getString(it) }),
    )

    private fun Cursor.doubleOrNull(column: String): Double? {
        val i = getColumnIndexOrThrow(column)
        return if (isNull(i)) null else getDouble(i)
    }
}

/** 搜尋字串的前處理，抽出來方便單元測試。 */
internal object FoodQuery {
    /** 去除前後空白、全形英數轉半形。 */
    fun normalize(input: String): String = buildString {
        input.trim().forEach { ch ->
            append(
                when {
                    ch == '\u3000' -> ' '
                    ch in '\uFF01'..'\uFF5E' -> (ch.code - 0xFEE0).toChar()
                    else -> ch
                },
            )
        }
    }.trim()

    fun escapeLike(text: String): String =
        text.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_")
}
