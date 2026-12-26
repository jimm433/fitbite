package app.fitbite.core.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** 最近搜尋過的關鍵字（真的點了結果才記），新的在前。 */
class SearchHistoryStore private constructor(context: Context) {
    private val prefs = context.getSharedPreferences("search_history", Context.MODE_PRIVATE)
    private val _items = MutableStateFlow(prefs.getString(KEY, null).orEmpty().split('\n').filter { it.isNotBlank() })
    val items: StateFlow<List<String>> = _items.asStateFlow()

    fun add(query: String) {
        val q = query.trim().replace('\n', ' ')
        if (q.isNotEmpty()) save((listOf(q) + _items.value.filter { it != q }).take(MAX))
    }

    fun clear() = save(emptyList())

    private fun save(list: List<String>) {
        prefs.edit().putString(KEY, list.joinToString("\n")).apply()
        _items.value = list
    }

    companion object {
        private const val KEY = "items"
        private const val MAX = 10

        @Volatile
        private var instance: SearchHistoryStore? = null

        fun getInstance(context: Context): SearchHistoryStore =
            instance ?: synchronized(this) { instance ?: SearchHistoryStore(context.applicationContext).also { instance = it } }
    }
}
