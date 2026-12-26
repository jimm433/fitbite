package app.fitbite.feature.profile

import android.app.KeyguardManager
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.fitbite.core.data.AppLockStore
import app.fitbite.core.designsystem.component.SegmentedSelector
import app.fitbite.core.designsystem.component.ToggleRow
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/** App 鎖開關；手機沒設螢幕鎖時不能開。 */
@Composable
internal fun AppLockRow() {
    val context = LocalContext.current
    val store = remember { AppLockStore.getInstance(context) }
    val enabled by store.enabled.collectAsStateWithLifecycle()
    ToggleRow(
        title = "App 鎖",
        description = "打開 FitBite 要用指紋、臉部或螢幕鎖",
        checked = enabled,
        onCheckedChange = { on ->
            if (on && context.getSystemService(KeyguardManager::class.java)?.isDeviceSecure != true) {
                Toast.makeText(context, "請先在手機設定裡設好螢幕鎖或指紋", Toast.LENGTH_LONG).show()
            } else {
                store.setEnabled(on)
            }
        },
        modifier = Modifier.padding(horizontal = 20.dp),
    )
}

/** PDF 報告：選天數後交給系統分享。 */
@Composable
internal fun PdfReportRow() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var choosing by remember { mutableStateOf(false) }
    var length by remember { mutableStateOf(30) }
    NavRow(title = "PDF 報告", value = "整理成一份，可列印或給營養師看", onClick = { choosing = true })
    if (choosing) {
        AlertDialog(
            onDismissRequest = { choosing = false },
            title = { Text("做一份 PDF 報告") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SegmentedSelector(
                        options = listOf(7, 30, 90).map { it to "$it 天" },
                        selected = length,
                        onSelect = { length = it },
                    )
                    Text("包含熱量、營養素、喝水、體重和每天吃的東西。")
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    choosing = false
                    scope.launch {
                        try {
                            context.startActivity(PdfReport.shareIntent(context, length))
                        } catch (e: CancellationException) {
                            throw e
                        } catch (_: Exception) {
                            Toast.makeText(context, "報告沒有做成功，請再試一次", Toast.LENGTH_SHORT).show()
                        }
                    }
                }) { Text("產生") }
            },
            dismissButton = { TextButton(onClick = { choosing = false }) { Text("取消") } },
        )
    }
}
