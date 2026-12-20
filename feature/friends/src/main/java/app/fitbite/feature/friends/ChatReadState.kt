package app.fitbite.feature.friends

import android.content.Context

/**
 * 每位好友「最新收到的留言時間」和「我上次看聊天的時間」，只存在這支手機。
 * 背景檢查（每 15 分鐘）會更新收到的時間，所以新留言標記最多晚 15 分鐘出現。
 */
internal object ChatReadState {
    private const val PREFS = "chat_read_state"
    private const val IN = "in_"
    private const val READ = "read_"

    fun markIncoming(context: Context, uid: String, atMillis: Long) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (atMillis > prefs.getLong(IN + uid, 0L)) prefs.edit().putLong(IN + uid, atMillis).apply()
    }

    fun markRead(context: Context, uid: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putLong(READ + uid, System.currentTimeMillis()).apply()
    }

    fun unreadUids(context: Context): Set<String> {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return prefs.all.keys.filter { it.startsWith(IN) }.map { it.removePrefix(IN) }
            .filter { uid -> prefs.getLong(IN + uid, 0L) > prefs.getLong(READ + uid, 0L) }
            .toSet()
    }
}
