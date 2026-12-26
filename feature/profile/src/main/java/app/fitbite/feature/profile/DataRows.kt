package app.fitbite.feature.profile

import android.app.ActivityManager
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import app.fitbite.core.data.CloudBackupStore
import app.fitbite.core.designsystem.component.ToggleRow

/** 系統的 Google 雲端備份開關；打開前先說明會存到哪裡。 */
@Composable
internal fun CloudBackupRow() {
    val context = LocalContext.current
    var enabled by remember { mutableStateOf(CloudBackupStore.isEnabled(context)) }
    var confirming by remember { mutableStateOf(false) }
    val set: (Boolean) -> Unit = {
        CloudBackupStore.setEnabled(context, it)
        enabled = it
    }
    ToggleRow(
        title = "Google 雲端備份",
        description = "手機閒置充電時自動備份到你的 Google 帳號",
        checked = enabled,
        onCheckedChange = { on -> if (on) confirming = true else set(false) },
        modifier = Modifier.padding(horizontal = 20.dp),
    )
    if (confirming) {
        AlertDialog(
            onDismissRequest = { confirming = false },
            title = { Text("備份到你的 Google 帳號？") },
            text = {
                Text(
                    "飲食、體重、喝水和設定會存到你自己的 Google 備份，用手機螢幕鎖加密，免費、不占雲端硬碟空間。身體照片不會上傳。\n\n" +
                        "手機要設螢幕鎖，並在「設定 → Google → 備份」打開備份。重裝 App 時系統會試著自動還原，但不保證一定成功，偶爾還是用「備份到檔案」存一份。",
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    set(true)
                    confirming = false
                }) { Text("打開") }
            },
            dismissButton = { TextButton(onClick = { confirming = false }) { Text("取消") } },
        )
    }
}

/** 刪除這支手機上的全部資料，要確認兩次。 */
@Composable
internal fun EraseRow() {
    val context = LocalContext.current
    var step by remember { mutableStateOf(0) }
    NavRow(title = "刪除全部資料", value = "清掉這支手機上的所有紀錄與設定", onClick = { step = 1 })
    if (step > 0) {
        AlertDialog(
            onDismissRequest = { step = 0 },
            title = { Text(if (step == 1) "刪除全部資料？" else "真的要刪除嗎？") },
            text = {
                Text(
                    if (step == 1) {
                        "飲食、體重、喝水、照片、自訂食物和設定都會清掉，App 會關閉並回到剛安裝的樣子。好友資料存在雲端，要先到「好友」右上角選單刪除。"
                    } else {
                        "刪除後沒辦法找回來。想留著的話，先按取消，再用「備份到檔案」存一份。"
                    },
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (step == 1) {
                        step = 2
                    } else {
                        step = 0
                        CloudBackupStore.setEnabled(context, false)
                        context.getSystemService(ActivityManager::class.java)?.clearApplicationUserData()
                    }
                }) { Text(if (step == 1) "繼續" else "全部刪除", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { step = 0 }) { Text("取消") } },
        )
    }
}

/** 白話的隱私說明。 */
@Composable
internal fun PrivacyRow() {
    var open by remember { mutableStateOf(false) }
    NavRow(title = "隱私說明", value = "哪些資料存在哪裡、誰看得到", onClick = { open = true })
    if (open) {
        AlertDialog(
            onDismissRequest = { open = false },
            title = { Text("隱私說明") },
            text = {
                Text(
                    text = PRIVACY,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                )
            },
            confirmButton = { TextButton(onClick = { open = false }) { Text("知道了") } },
        )
    }
}

private val PRIVACY = """
    存在這支手機
    飲食、體重、體脂、喝水、照片、花費和設定都只存在手機裡，由手機本身的加密保護。

    健康資料
    從 Health Connect 讀到的步數、睡眠、運動和體重只用來在 App 裡顯示和計算。打開「寫回」時，才會把飲食和喝水寫進 Health Connect。

    Google 雲端備份
    預設關閉。打開後由系統加密存進你自己的 Google 帳號。

    好友功能
    登入後才會用到雲端。好友看得到名稱、連續天數、今天有沒有記錄、夥伴、喝水是否達標，以及你自己選擇分享的心情、餐點名稱、生日和回答。體重和熱量數字不會分享。留言只有你們兩個人看得到。

    掃條碼
    手機裡找不到時，會把條碼數字送到 Open Food Facts 查詢，不會附上你的資料。

    刪除
    「資料 → 刪除全部資料」清掉手機裡的；「好友 → 右上角選單 → 刪除雲端好友資料」清掉雲端的。
""".trimIndent()
