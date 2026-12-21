package app.fitbite.feature.friends

import android.content.ClipData
import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * 把手機上這個 App 的安裝檔分享出去（例如用 LINE 傳給朋友），
 * 因為程式碼放在私人 repo，朋友沒辦法自己下載。
 */
internal object AppShare {
    suspend fun shareIntent(context: Context, friendCode: String? = null): Intent = withContext(Dispatchers.IO) {
        val source = File(context.applicationInfo.sourceDir)
        val dir = File(context.cacheDir, "share").apply { mkdirs() }
        val apk = File(dir, "FitBite.apk")
        source.copyTo(apk, overwrite = true)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.appshare", apk)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "application/vnd.android.package-archive"
            putExtra(Intent.EXTRA_STREAM, uri)
            val codeLine = friendCode?.let { "輸入我的好友代碼 $it " } ?: "輸入我的好友代碼"
            putExtra(Intent.EXTRA_TEXT, "這是 FitBite 安裝檔，裝好後到「好友」分頁用 Google 登入，${codeLine}就能一起記錄！")
            clipData = ClipData.newRawUri("FitBite.apk", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        Intent.createChooser(send, "把 FitBite 傳給朋友")
    }
}

class AppShareProvider : FileProvider()
