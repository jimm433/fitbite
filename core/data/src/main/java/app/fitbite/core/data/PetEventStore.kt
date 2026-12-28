package app.fitbite.core.data

import android.content.Context
import app.fitbite.core.domain.PetEvent
import app.fitbite.core.domain.Rewards
import app.fitbite.core.model.Mascot
import app.fitbite.core.model.Outfit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.time.DateTimeException
import java.time.LocalDate

/** 官方活動。讀網頁版放的 events.json，不送出任何資料；沒網路就用上次讀到的。 */
class PetEventStore private constructor(context: Context) {
    private val prefs = context.getSharedPreferences("pet_events", Context.MODE_PRIVATE)
    private val _events = MutableStateFlow(parse(prefs.getString(KEY, null).orEmpty()).orEmpty())
    val events: StateFlow<List<PetEvent>> = _events.asStateFlow()

    /** 這個活動跳過手機通知了沒；一檔最多一次。 */
    fun told(event: PetEvent): Boolean = event.id in prefs.getStringSet(TOLD, null).orEmpty()

    fun markTold(event: PetEvent) {
        prefs.edit().putStringSet(TOLD, prefs.getStringSet(TOLD, null).orEmpty() + event.id).apply()
    }

    /** 太久沒看才去問有沒有新活動。 */
    suspend fun refresh(now: Long = System.currentTimeMillis()) {
        if (now - prefs.getLong(CHECKED, 0) in 0 until EVERY_MS) return
        val text = withContext(Dispatchers.IO) { download() } ?: return
        val fresh = parse(text) ?: return
        prefs.edit().putString(KEY, text).putLong(CHECKED, now).apply()
        _events.value = fresh
    }

    private fun download(): String? {
        val link = try {
            URL(ADDRESS).openConnection() as HttpURLConnection
        } catch (_: IOException) {
            return null
        }
        return try {
            link.connectTimeout = 8_000
            link.readTimeout = 8_000
            if (link.responseCode == 200) link.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() } else null
        } catch (_: IOException) {
            null
        } finally {
            link.disconnect()
        }
    }

    companion object {
        private const val ADDRESS = "https://jimm433.github.io/fitbite/events.json"
        private const val KEY = "events"
        private const val TOLD = "told"
        private const val CHECKED = "checked"
        private const val EVERY_MS = 6 * 60 * 60 * 1000L

        @Volatile
        private var instance: PetEventStore? = null

        fun getInstance(context: Context): PetEventStore =
            instance ?: synchronized(this) { instance ?: PetEventStore(context.applicationContext).also { instance = it } }

        /** 不認得的夥伴、玩法（要更新 App 才有）和寫壞的活動略過；整份讀不懂就是 null。 */
        fun parse(text: String): List<PetEvent>? = try {
            val list = JSONObject(text).getJSONArray("events")
            (0 until list.length()).mapNotNull { i -> list.optJSONObject(i)?.let(::one) }
        } catch (_: JSONException) {
            null
        }

        private fun one(o: JSONObject): PetEvent? = try {
            val start = LocalDate.parse(o.getString("start")).toEpochDay()
            val kind = PetEvent.Kind.entries.firstOrNull { it.name == o.optString("kind", PetEvent.Kind.EGG.name) }
            val pet = Mascot.entries.firstOrNull { it.name == o.getString("pet") }
            val days = o.getInt("days")
            val tasks = o.optInt("tasks")
            val hat = Outfit.Hat.entries.firstOrNull { it.prize && it.name == o.optString("hat") }
            val egg = kind == PetEvent.Kind.EGG
            if (kind == null || pet == null || days < 1 || (egg && (tasks < 1 || pet !in Rewards.FROM_EGG))) null
            else PetEvent(o.getString("id"), pet, o.getString("title"), o.getString("text"), start, start + days - 1, tasks, kind, hat)
        } catch (_: JSONException) {
            null
        } catch (_: DateTimeException) {
            null
        }
    }
}
