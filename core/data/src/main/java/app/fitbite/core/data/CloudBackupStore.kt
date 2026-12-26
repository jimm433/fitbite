package app.fitbite.core.data

import android.content.Context

/** 要不要讓系統把紀錄備份到使用者自己的 Google 帳號，預設不要。 */
object CloudBackupStore {
    private const val FILE = "cloud_backup"
    private const val KEY = "enabled"

    fun isEnabled(context: Context): Boolean =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getBoolean(KEY, false)

    fun setEnabled(context: Context, on: Boolean) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putBoolean(KEY, on).apply()
    }
}
