package app.fitbite.feature.profile

import app.fitbite.core.data.MascotRepository
import app.fitbite.core.data.MascotPreference
import app.fitbite.core.designsystem.component.BackHeader
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.fitbite.core.data.NotificationRules
import app.fitbite.core.designsystem.component.SectionLabel
import app.fitbite.core.designsystem.component.SegmentedSelector
import app.fitbite.core.designsystem.component.ToggleRow
import app.fitbite.core.domain.NotificationPolicy.WeightReminder

/** 「我的 → 通知規則」：安靜時段、每天最多幾則、量體重提醒、活動通知。 */
@Composable
fun NotificationSettingsRoute(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val rules = remember { NotificationRules.getInstance(context) }
    val state by rules.state.collectAsStateWithLifecycle()
    val pet by remember { MascotRepository.getInstance(context).preference }.collectAsStateWithLifecycle<MascotPreference?>(initialValue = null)
    var editingStart by remember { mutableStateOf<Boolean?>(null) }
    var pendingWeight by remember { mutableStateOf(WeightReminder.OFF) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) rules.update { it.copy(weight = pendingWeight) }
    }

    editingStart?.let { isStart ->
        MinutePickerDialog(
            title = if (isStart) "幾點開始安靜" else "幾點結束",
            initial = if (isStart) state.quietStart else state.quietEnd,
            onDismiss = { editingStart = null },
            onConfirm = { m ->
                rules.update { if (isStart) it.copy(quietStart = m) else it.copy(quietEnd = m) }
                editingStart = null
            },
        )
    }

    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 32.dp),
    ) {
        BackHeader("通知規則", onBack)
        Column(modifier = Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
            Panel {
                Column(modifier = Modifier.padding(vertical = 8.dp)) {
                    ToggleRow(
                        title = "安靜時段",
                        description = "這段時間不送提醒，好友訊息會安靜地出現",
                        checked = state.quietOn,
                        onCheckedChange = { on -> rules.update { it.copy(quietOn = on) } },
                        modifier = Modifier.padding(horizontal = 20.dp),
                    )
                    if (state.quietOn) {
                        NavRow("開始", state.quietStart.asClock(), onClick = { editingStart = true })
                        NavRow("結束", state.quietEnd.asClock(), onClick = { editingStart = false })
                    }
                }
            }
            Panel {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionLabel("一天最多幾則提醒（不含好友訊息）")
                    SegmentedSelector(
                        options = listOf(4 to "4 則", 6 to "6 則", 10 to "10 則", 0 to "不限"),
                        selected = state.dailyCap ?: 0,
                        onSelect = { n -> rules.update { it.copy(dailyCap = n.takeIf { v -> v > 0 }) } },
                    )
                }
            }
            Panel {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionLabel("早上提醒我量體重")
                    SegmentedSelector(
                        options = WeightReminder.entries.map { it to it.labelZh },
                        selected = state.weight,
                        onSelect = { mode ->
                            val needsPermission = mode != WeightReminder.OFF && Build.VERSION.SDK_INT >= 33 &&
                                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                                PackageManager.PERMISSION_GRANTED
                            if (needsPermission) {
                                pendingWeight = mode
                                permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                rules.update { it.copy(weight = mode) }
                            }
                        },
                    )
                    Text(
                        "那天已經量過就不會提醒。",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            // 藏起夥伴的人看不到活動，也不會收到通知。
            if (pet?.visible == true) Panel {
                ToggleRow(
                    title = "官方活動開始",
                    description = "一檔活動最多通知一次",
                    checked = state.events,
                    onCheckedChange = { on -> rules.update { it.copy(events = on) } },
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                )
            }
            Text(
                "用餐提醒是你自己選的時間，所以不受安靜時段影響。",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

internal fun Int.asClock(): String = "%02d:%02d".format(this / 60, this % 60)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MinutePickerDialog(title: String, initial: Int, onDismiss: () -> Unit, onConfirm: (Int) -> Unit) {
    val picker = rememberTimePickerState(initialHour = initial / 60, initialMinute = initial % 60, is24Hour = true)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { TimePicker(state = picker) },
        confirmButton = { TextButton(onClick = { onConfirm(picker.hour * 60 + picker.minute) }) { Text("確定") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
}
