package app.fitbite.feature.profile

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import app.fitbite.core.data.BackupManager
import kotlinx.coroutines.launch
import java.time.LocalDate

/** 「我的 → 資料」裡的備份與還原兩列。 */
@Composable
internal fun BackupRows(divider: @Composable () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var confirmRestore by remember { mutableStateOf(false) }
    var restored by remember { mutableStateOf(false) }

    val createBackup = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val ok = runCatching {
                context.contentResolver.openOutputStream(uri)?.use { BackupManager.export(context, it) }
                    ?: error("no stream")
            }.isSuccess
            context.toast(if (ok) "備份完成" else "備份失敗，換個位置再試一次")
        }
    }
    val openBackup = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val result = runCatching {
                context.contentResolver.openInputStream(uri)?.use { BackupManager.stageRestore(context, it) }
                    ?: error("no stream")
            }
            if (result.isSuccess) restored = true else context.toast("這個檔案不能用：不是 FitBite 備份檔，或是更新版 App 做的，請先更新 App")
        }
    }

    NavRow(
        title = "備份到檔案",
        value = "紀錄、自訂食物與設定，存到雲端硬碟或電腦",
        onClick = { createBackup.launch("fitbite-backup-${LocalDate.now()}.zip") },
    )
    divider()
    CloudBackupRow()
    divider()
    NavRow(title = "從備份還原", value = "換手機或重灌後用", onClick = { confirmRestore = true })

    if (confirmRestore) {
        AlertDialog(
            onDismissRequest = { confirmRestore = false },
            title = { Text("從備份還原？") },
            text = { Text("目前手機上的紀錄、自訂食物與設定會被備份檔的內容取代。") },
            confirmButton = {
                TextButton(onClick = {
                    confirmRestore = false
                    openBackup.launch(arrayOf("application/zip", "application/octet-stream"))
                }) { Text("選擇備份檔") }
            },
            dismissButton = { TextButton(onClick = { confirmRestore = false }) { Text("取消") } },
        )
    }

    if (restored) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text("備份已讀取") },
            text = { Text("FitBite 需要重新開啟才會換上備份。按「關閉 App」後，再從桌面打開即可。") },
            confirmButton = {
                TextButton(onClick = {
                    context.findActivity()?.finishAffinity()
                    Runtime.getRuntime().exit(0)
                }) { Text("關閉 App") }
            },
        )
    }
}

private fun Context.toast(text: String) = Toast.makeText(this, text, Toast.LENGTH_SHORT).show()

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
