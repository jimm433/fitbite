package app.fitbite.core.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import app.fitbite.core.domain.ShoppingList
import app.fitbite.core.domain.WeekPlanner
import app.fitbite.core.domain.DiaryMath
import app.fitbite.core.model.DiaryEntry
import app.fitbite.core.model.MealType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.withContext

data class PlanEntry(val id: Long, val slot: WeekPlanner.Slot, val done: Boolean)

data class ShoppingItem(val id: Long, val name: String, val amount: String, val checked: Boolean)

/** 冰箱裡的東西；[expiresOn] 是 epochDay，沒填就是 null。 */
data class PantryItem(val id: Long, val name: String, val amount: String, val expiresOn: Long?)

/** 七日計畫、採購清單與冰箱，存在 diary.db（會一起備份）。 */
@OptIn(ExperimentalCoroutinesApi::class)
class PlannerRepository private constructor(private val helper: DiaryDatabaseHelper) {
    private val version = MutableStateFlow(0)

    fun plan(fromDay: Long, toDay: Long): Flow<List<PlanEntry>> = query(
        "SELECT * FROM plan_item WHERE epoch_day BETWEEN ? AND ? ORDER BY epoch_day, id",
        fromDay.toString(),
        toDay.toString(),
    ) { c ->
        PlanEntry(
            id = c.long("id"),
            slot = WeekPlanner.Slot(
                epochDay = c.long("epoch_day"),
                meal = MealType.entries.firstOrNull { it.name == c.text("meal") } ?: MealType.LUNCH,
                name = c.text("name"),
                foodId = c.textOrNull("food_id"),
                grams = c.doubleOrNull("grams"),
                kcal = c.long("kcal").toInt(),
                proteinG = c.doubleOrNull("protein_g"),
                carbG = c.doubleOrNull("carb_g"),
                fatG = c.doubleOrNull("fat_g"),
                recipe = c.long("recipe") == 1L,
            ),
            done = c.long("done") == 1L,
        )
    }

    /** 換掉這段日子還沒吃的計畫；已經吃過的留著。 */
    suspend fun replacePlan(fromDay: Long, toDay: Long, slots: List<WeekPlanner.Slot>) = write { db ->
        db.beginTransaction()
        try {
            db.delete("plan_item", "epoch_day BETWEEN ? AND ? AND done = 0", arrayOf(fromDay.toString(), toDay.toString()))
            val kept = db.rawQuery(
                "SELECT epoch_day, meal FROM plan_item WHERE epoch_day BETWEEN ? AND ?",
                arrayOf(fromDay.toString(), toDay.toString()),
            ).use { c -> buildSet { while (c.moveToNext()) add(c.getLong(0) to c.getString(1)) } }
            slots.filterNot { (it.epochDay to it.meal.name) in kept }.forEach { db.insert("plan_item", null, values(it)) }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    suspend fun swap(id: Long, slot: WeekPlanner.Slot) = write { db ->
        db.update("plan_item", values(slot), "id = ?", arrayOf(id.toString()))
    }

    suspend fun setDone(id: Long, done: Boolean) = write { db ->
        db.update("plan_item", ContentValues().apply { put("done", if (done) 1 else 0) }, "id = ?", arrayOf(id.toString()))
    }

    /** 照計畫吃了：記進飲食紀錄並打勾，回傳紀錄 id。資料庫裡的食物連糖、鈉、纖維一起記。 */
    suspend fun eat(entry: PlanEntry, diary: DiaryRepository, foods: FoodRepository): Long {
        val s = entry.slot
        val now = System.currentTimeMillis()
        val food = s.foodId?.let { foods.getByIds(listOf(it)).firstOrNull() }
        val grams = s.grams
        val id = diary.add(
            if (food != null && grams != null) DiaryMath.entryFor(food, grams, s.meal, s.epochDay, now)
            else DiaryEntry(
                epochDay = s.epochDay,
                mealType = s.meal,
                foodId = s.foodId,
                name = s.name,
                grams = grams,
                kcal = s.kcal.toDouble(),
                proteinG = s.proteinG,
                carbG = s.carbG,
                fatG = s.fatG,
                createdAtMillis = now,
            ),
        )
        setDone(entry.id, true)
        return id
    }

    /** 復原 [eat]。 */
    suspend fun uneat(entry: PlanEntry, diary: DiaryRepository, diaryId: Long) {
        diary.delete(diaryId)
        setDone(entry.id, false)
    }

    suspend fun removePlan(id: Long) = write { it.delete("plan_item", "id = ?", arrayOf(id.toString())) }

    /** 復原 [removePlan]。 */
    suspend fun restorePlan(entry: PlanEntry) = write { db ->
        db.insert("plan_item", null, values(entry.slot).apply {
            put("id", entry.id)
            put("done", if (entry.done) 1 else 0)
        })
    }

    val shopping: Flow<List<ShoppingItem>> = query("SELECT * FROM shopping_item ORDER BY checked, id") { c ->
        ShoppingItem(c.long("id"), c.text("name"), c.text("amount"), c.long("checked") == 1L)
    }

    /** 加進採購清單；同名又還沒買的項目用新的份量取代，不會重複出現。 */
    suspend fun addShopping(lines: List<ShoppingList.Line>) = write { db ->
        lines.filter { it.name.isNotBlank() }.forEach { line ->
            db.delete("shopping_item", "name = ? AND checked = 0", arrayOf(line.name))
            db.insert(
                "shopping_item",
                null,
                ContentValues().apply {
                    put("name", line.name)
                    put("amount", line.amount)
                    put("checked", 0)
                },
            )
        }
    }

    suspend fun setChecked(id: Long, checked: Boolean) = write { db ->
        db.update("shopping_item", ContentValues().apply { put("checked", if (checked) 1 else 0) }, "id = ?", arrayOf(id.toString()))
    }

    suspend fun removeShopping(id: Long) = write { it.delete("shopping_item", "id = ?", arrayOf(id.toString())) }

    /** 復原 [removeShopping]；放回原本的位置。 */
    suspend fun restoreShopping(item: ShoppingItem) = write { db ->
        db.insert(
            "shopping_item",
            null,
            ContentValues().apply {
                put("id", item.id)
                put("name", item.name)
                put("amount", item.amount)
                put("checked", if (item.checked) 1 else 0)
            },
        )
    }

    /** 打勾的項目放進冰箱並從清單移除。 */
    suspend fun checkedToPantry() = write { db ->
        db.beginTransaction()
        try {
            db.execSQL("INSERT INTO pantry_item (name, amount) SELECT name, amount FROM shopping_item WHERE checked = 1")
            db.delete("shopping_item", "checked = 1", null)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    /** 快到期的在前，沒填日期的在後。 */
    val pantry: Flow<List<PantryItem>> = query(
        "SELECT * FROM pantry_item ORDER BY expires_on IS NULL, expires_on, id",
    ) { c -> PantryItem(c.long("id"), c.text("name"), c.text("amount"), c.longOrNull("expires_on")) }

    suspend fun savePantry(item: PantryItem) = write { db ->
        val values = ContentValues().apply {
            put("name", item.name)
            put("amount", item.amount)
            put("expires_on", item.expiresOn)
        }
        if (item.id == 0L) db.insert("pantry_item", null, values)
        else db.update("pantry_item", values, "id = ?", arrayOf(item.id.toString()))
    }

    suspend fun removePantry(id: Long) = write { it.delete("pantry_item", "id = ?", arrayOf(id.toString())) }

    /** 復原 [removePantry]；放回原本的位置。 */
    suspend fun restorePantry(item: PantryItem) = write { db ->
        db.insert(
            "pantry_item",
            null,
            ContentValues().apply {
                put("id", item.id)
                put("name", item.name)
                put("amount", item.amount)
                put("expires_on", item.expiresOn)
            },
        )
    }

    private fun values(s: WeekPlanner.Slot) = ContentValues().apply {
        put("epoch_day", s.epochDay)
        put("meal", s.meal.name)
        put("name", s.name)
        put("food_id", s.foodId)
        put("grams", s.grams)
        put("kcal", s.kcal)
        put("protein_g", s.proteinG)
        put("carb_g", s.carbG)
        put("fat_g", s.fatG)
        put("recipe", if (s.recipe) 1 else 0)
    }

    private suspend fun write(block: (android.database.sqlite.SQLiteDatabase) -> Unit) {
        withContext(Dispatchers.IO) { block(helper.writableDatabase) }
        version.value++
    }

    private fun <T> query(sql: String, vararg args: String, map: (Cursor) -> T): Flow<List<T>> = version
        .mapLatest {
            helper.readableDatabase.rawQuery(sql, args).use { c -> buildList { while (c.moveToNext()) add(map(c)) } }
        }
        .flowOn(Dispatchers.IO)

    private fun Cursor.long(column: String) = getLong(getColumnIndexOrThrow(column))
    private fun Cursor.text(column: String): String = getString(getColumnIndexOrThrow(column)).orEmpty()
    private fun Cursor.longOrNull(column: String) = getColumnIndexOrThrow(column).let { if (isNull(it)) null else getLong(it) }
    private fun Cursor.doubleOrNull(column: String) = getColumnIndexOrThrow(column).let { if (isNull(it)) null else getDouble(it) }
    private fun Cursor.textOrNull(column: String) = getColumnIndexOrThrow(column).let { if (isNull(it)) null else getString(it) }

    companion object {
        internal val TABLES = listOf(
            "CREATE TABLE IF NOT EXISTS plan_item (id INTEGER PRIMARY KEY AUTOINCREMENT, epoch_day INTEGER NOT NULL, " +
                "meal TEXT NOT NULL, name TEXT NOT NULL, food_id TEXT, grams REAL, kcal INTEGER NOT NULL, protein_g REAL, " +
                "carb_g REAL, fat_g REAL, recipe INTEGER NOT NULL DEFAULT 0, done INTEGER NOT NULL DEFAULT 0)",
            "CREATE TABLE IF NOT EXISTS shopping_item (id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT NOT NULL, " +
                "amount TEXT NOT NULL DEFAULT '', checked INTEGER NOT NULL DEFAULT 0)",
            "CREATE TABLE IF NOT EXISTS pantry_item (id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT NOT NULL, " +
                "amount TEXT NOT NULL DEFAULT '', expires_on INTEGER)",
        )

        @Volatile
        private var instance: PlannerRepository? = null

        fun getInstance(context: Context): PlannerRepository =
            instance ?: synchronized(this) {
                instance ?: PlannerRepository(DiaryDatabaseHelper.getInstance(context)).also { instance = it }
            }
    }
}
