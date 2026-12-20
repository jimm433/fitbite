package app.fitbite.core.data

import android.content.Context

/** 本機統計：送出過幾次好友互動（給成就徽章用，不上傳）。 */
object SocialStats {
    private const val PREFS = "social_stats"
    private const val KEY_SENT = "interactions_sent"

    fun interactionsSent(context: Context): Int =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt(KEY_SENT, 0)

    fun recordSent(context: Context) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs.edit().putInt(KEY_SENT, prefs.getInt(KEY_SENT, 0) + 1).apply()
    }
}
