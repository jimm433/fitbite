package app.fitbite.core.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * 本機備份：把紀錄資料庫、自訂食物與設定打包成一個 zip，讓使用者自己存到雲端硬碟或電腦。
 *
 * 還原不直接覆蓋正在使用的資料庫：先解到 files/pending_restore，
 * 下次 App 啟動、還沒開任何資料庫前才換上（見 [applyPendingRestore]）。
 */
object BackupManager {
    private const val MARKER = "fitbite-backup.txt"
    private const val PENDING = "pending_restore"
    private const val READY = ".ready"
    private val DATABASES = listOf("diary.db", "foods.db")
    private val SECRET_STORES = setOf("ai.preferences_pb")
    private val DB_SUFFIXES = listOf("", "-wal", "-shm", "-journal")
    // 重灌後還想留著的本機小資料（好友暱稱、置頂、一起記錄天數、互動次數、徽章、夥伴親密度）。
    private val PREF_FILES = listOf(
        "friend_nicknames", "pinned_friends", "duo_days", "social_stats",
        "hidden_challenges", "badge_progress", "chat_read_state", "interaction_days", "spark_days",
        "friend_notes", "friend_groups", "friend_notify", "muted_friends", "pet_bond", "advice", "search_history", "notification_rules", "food_budget", "routine", "outfit", "hidden_birthday", "rewards", "fasting",
    ).map { "$it.xml" }

    private fun prefsDir(context: Context) = File(context.applicationInfo.dataDir, "shared_prefs")

    class InvalidBackup : Exception("這不是 FitBite 的備份檔，或是用更新版的 App 備份的。")

    suspend fun export(context: Context, out: OutputStream) = withContext(Dispatchers.IO) {
        // 先把 WAL 寫回主檔，備份才完整。
        try {
            DiaryDatabaseHelper.getInstance(context).writableDatabase
                .rawQuery("PRAGMA wal_checkpoint(FULL)", null).use { it.moveToFirst() }
        } catch (_: Exception) {
            // 做不到也沒關係，SQLite 檔本身仍可用。
        }
        ZipOutputStream(out.buffered()).use { zip ->
            zip.putNextEntry(ZipEntry(MARKER))
            zip.write("FitBite backup v1\n".toByteArray())
            zip.closeEntry()
            DATABASES.forEach { name ->
                DB_SUFFIXES.forEach { suffix ->
                    val f = context.getDatabasePath(name + suffix)
                    if (f.isFile) zip.addFile("databases/${f.name}", f)
                }
            }
            // 不備份 API 金鑰之類的機密設定。
            File(context.filesDir, "datastore").listFiles()?.filter { it.isFile && it.name !in SECRET_STORES }?.forEach {
                zip.addFile("datastore/${it.name}", it)
            }
            PREF_FILES.map { File(prefsDir(context), it) }.filter { it.isFile }.forEach {
                zip.addFile("prefs/${it.name}", it)
            }
        }
    }

    /** 檢查並暫存備份檔；成功後 App 需要重新啟動才會換上。 */
    suspend fun stageRestore(context: Context, input: InputStream) = withContext(Dispatchers.IO) {
        val pending = File(context.filesDir, PENDING)
        pending.deleteRecursively()
        pending.mkdirs()
        var valid = false
        try {
            ZipInputStream(input.buffered()).use { zip ->
                while (true) {
                    val entry = zip.nextEntry ?: break
                    val name = entry.name
                    when {
                        name == MARKER -> valid = true
                        entry.isDirectory -> Unit
                        isAllowed(name) -> {
                            val target = File(pending, name)
                            target.parentFile?.mkdirs()
                            target.outputStream().use { zip.copyTo(it) }
                        }
                    }
                }
            }
            if (!valid || !usableDiary(File(pending, "databases/diary.db"))) throw InvalidBackup()
            File(pending, READY).createNewFile()
        } catch (e: Exception) {
            pending.deleteRecursively()
            throw if (e is InvalidBackup) e else InvalidBackup()
        }
    }

    /** 打得開、而且不是更新版 App 做的備份，才換得上去；否則 App 之後會打不開資料庫。 */
    private fun usableDiary(file: File): Boolean = file.isFile && try {
        SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READWRITE).use { db ->
            db.version in 1..DiaryDatabaseHelper.VERSION &&
                db.rawQuery("SELECT COUNT(*) FROM entry", null).use { it.moveToFirst() }
        }
    } catch (_: Exception) {
        false
    }

    /** 在 Application.onCreate 最前面呼叫：有待還原的備份就換上。 */
    fun applyPendingRestore(context: Context) {
        val pending = File(context.filesDir, PENDING)
        if (!File(pending, READY).isFile) {
            if (pending.exists()) pending.deleteRecursively()
            return
        }
        val dbDir = context.getDatabasePath("diary.db").parentFile ?: return
        val storeDir = File(context.filesDir, "datastore")
        // 先把目前的資料搬到 rollback，換上失敗就搬回來，不會兩邊都沒有、也不會每次開 App 都當掉。
        val rollback = File(context.filesDir, "restore_rollback").apply { deleteRecursively() }
        val oldDb = File(rollback, "databases").apply { mkdirs() }
        val oldStore = File(rollback, "datastore").apply { mkdirs() }
        val prefsDir = prefsDir(context)
        val oldPrefs = File(rollback, "prefs").apply { mkdirs() }
        try {
            dbDir.mkdirs()
            DATABASES.forEach { name ->
                DB_SUFFIXES.forEach { suffix ->
                    val f = File(dbDir, name + suffix)
                    if (f.exists()) f.copyTo(File(oldDb, f.name), overwrite = true)
                }
            }
            storeDir.listFiles()?.filter { it.isFile && it.name !in SECRET_STORES }?.forEach {
                it.copyTo(File(oldStore, it.name), overwrite = true)
            }
            PREF_FILES.map { File(prefsDir, it) }.filter { it.isFile }.forEach {
                it.copyTo(File(oldPrefs, it.name), overwrite = true)
            }

            DATABASES.forEach { name -> DB_SUFFIXES.forEach { File(dbDir, name + it).delete() } }
            File(pending, "databases").listFiles()?.forEach { it.copyTo(File(dbDir, it.name), overwrite = true) }
            storeDir.listFiles()?.filter { it.name !in SECRET_STORES }?.forEach { it.deleteRecursively() }
            File(pending, "datastore").listFiles()?.let { files ->
                storeDir.mkdirs()
                files.forEach { it.copyTo(File(storeDir, it.name), overwrite = true) }
            }
            // 舊版備份沒有 prefs 資料夾：這時保留手機上現有的，不清掉。
            File(pending, "prefs").listFiles()?.let { files ->
                prefsDir.mkdirs()
                files.forEach { it.copyTo(File(prefsDir, it.name), overwrite = true) }
            }
        } catch (_: Exception) {
            // 換上失敗：還原成原本的資料。
            try {
                DATABASES.forEach { name -> DB_SUFFIXES.forEach { File(dbDir, name + it).delete() } }
                oldDb.listFiles()?.forEach { it.copyTo(File(dbDir, it.name), overwrite = true) }
                storeDir.listFiles()?.filter { it.name !in SECRET_STORES }?.forEach { it.deleteRecursively() }
                oldStore.listFiles()?.forEach { storeDir.mkdirs(); it.copyTo(File(storeDir, it.name), overwrite = true) }
                PREF_FILES.forEach { File(prefsDir, it).delete() }
                oldPrefs.listFiles()?.forEach { prefsDir.mkdirs(); it.copyTo(File(prefsDir, it.name), overwrite = true) }
            } catch (_: Exception) {
                // 退回也失敗時，至少別讓 App 每次啟動都當掉。
            }
        } finally {
            pending.deleteRecursively()
            rollback.deleteRecursively()
        }
    }

    // 只接受預期的檔名，避免 zip 路徑穿越。
    private fun isAllowed(name: String): Boolean {
        val parts = name.split('/')
        if (parts.size != 2 || parts[1].isEmpty() || parts[1].startsWith(".") || parts[1].contains("..")) return false
        return when (parts[0]) {
            "databases" -> DATABASES.any { db -> DB_SUFFIXES.any { parts[1] == db + it } }
            "datastore" -> parts[1].endsWith(".preferences_pb") && parts[1] !in SECRET_STORES
            "prefs" -> parts[1] in PREF_FILES
            else -> false
        }
    }

    private fun ZipOutputStream.addFile(path: String, file: File) {
        putNextEntry(ZipEntry(path))
        file.inputStream().use { it.copyTo(this) }
        closeEntry()
    }
}
