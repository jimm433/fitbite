package app.fitbite.core.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import app.fitbite.core.model.DiaryEntry
import app.fitbite.core.model.MealType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.withContext

/** 常用組合：一次記錄好幾樣固定一起吃的東西。 */
data class MealTemplate(val id: Long, val name: String, val items: List<DiaryEntry>) {
    val kcal: Double get() = items.sumOf { it.kcal }
}

interface TemplateRepository {
    val templates: Flow<List<MealTemplate>>

    /** 用 [items] 的內容存成一個組合（餐別、日期等欄位不保存）。 */
    suspend fun save(name: String, items: List<DiaryEntry>)
    suspend fun delete(id: Long)

    companion object {
        @Volatile
        private var instance: TemplateRepository? = null

        fun getInstance(context: Context): TemplateRepository =
            instance ?: synchronized(this) {
                instance ?: SqliteTemplateRepository(DiaryDatabaseHelper.getInstance(context)).also { instance = it }
            }
    }
}

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
internal class SqliteTemplateRepository(private val helper: DiaryDatabaseHelper) : TemplateRepository {
    private val version = MutableStateFlow(0)

    override val templates: Flow<List<MealTemplate>> = version
        .mapLatest {
            val db = helper.readableDatabase
            val names = db.rawQuery("SELECT id, name FROM meal_template ORDER BY created_at DESC", null).use { c ->
                buildList { while (c.moveToNext()) add(c.getLong(0) to c.getString(1)) }
            }
            names.map { (id, name) ->
                val items = db.rawQuery(
                    "SELECT * FROM template_item WHERE template_id = ? ORDER BY position",
                    arrayOf(id.toString()),
                ).use { c -> buildList { while (c.moveToNext()) add(c.toItem()) } }
                MealTemplate(id, name, items)
            }
        }
        .flowOn(Dispatchers.IO)

    override suspend fun save(name: String, items: List<DiaryEntry>) {
        withContext(Dispatchers.IO) {
            val db = helper.writableDatabase
            db.beginTransaction()
            try {
                val id = db.insertOrThrow(
                    "meal_template",
                    null,
                    ContentValues().apply {
                        put("name", name)
                        put("created_at", System.currentTimeMillis())
                    },
                )
                items.forEachIndexed { i, e ->
                    db.insertOrThrow(
                        "template_item",
                        null,
                        ContentValues().apply {
                            put("template_id", id)
                            put("position", i)
                            put("food_id", e.foodId)
                            put("name", e.name)
                            put("grams", e.grams)
                            put("kcal", e.kcal)
                            put("protein_g", e.proteinG)
                            put("carb_g", e.carbG)
                            put("fat_g", e.fatG)
                            put("sugar_g", e.sugarG)
                            put("fiber_g", e.fiberG)
                            put("sodium_mg", e.sodiumMg)
                        },
                    )
                }
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        }
        version.value++
    }

    override suspend fun delete(id: Long) {
        withContext(Dispatchers.IO) {
            val db = helper.writableDatabase
            db.delete("template_item", "template_id = ?", arrayOf(id.toString()))
            db.delete("meal_template", "id = ?", arrayOf(id.toString()))
        }
        version.value++
    }

    private fun Cursor.toItem(): DiaryEntry {
        fun d(col: String) = getColumnIndexOrThrow(col).let { if (isNull(it)) null else getDouble(it) }
        return DiaryEntry(
            epochDay = 0,
            mealType = MealType.SNACK,
            foodId = getColumnIndexOrThrow("food_id").let { if (isNull(it)) null else getString(it) },
            name = getString(getColumnIndexOrThrow("name")),
            grams = d("grams"),
            kcal = d("kcal") ?: 0.0,
            proteinG = d("protein_g"),
            carbG = d("carb_g"),
            fatG = d("fat_g"),
            createdAtMillis = 0,
            sugarG = d("sugar_g"),
            fiberG = d("fiber_g"),
            sodiumMg = d("sodium_mg"),
        )
    }
}

internal fun createTemplateTables(db: SQLiteDatabase) {
    db.execSQL(
        "CREATE TABLE IF NOT EXISTS meal_template (id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT NOT NULL, created_at INTEGER NOT NULL)",
    )
    db.execSQL(
        """
        CREATE TABLE IF NOT EXISTS template_item (
            template_id INTEGER NOT NULL,
            position INTEGER NOT NULL,
            food_id TEXT,
            name TEXT NOT NULL,
            grams REAL,
            kcal REAL NOT NULL,
            protein_g REAL,
            carb_g REAL,
            fat_g REAL,
            sugar_g REAL,
            fiber_g REAL,
            sodium_mg REAL
        )
        """.trimIndent(),
    )
}
