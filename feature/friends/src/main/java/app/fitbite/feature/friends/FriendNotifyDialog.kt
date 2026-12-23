package app.fitbite.feature.friends

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import app.fitbite.core.domain.FriendNotifyKind

/** 好友通知設定：每一類可以單獨關掉。 */
@Composable
internal fun FriendNotifyDialog(
    onDismiss: () -> Unit,
    mutedNames: Map<String, String> = emptyMap(),
    onUnmute: (String) -> Unit = {},
) {
    val context = LocalContext.current
    val state = remember {
        mutableStateMapOf<FriendNotifyKind, Boolean>().apply {
            FriendNotifyKind.entries.forEach { put(it, FriendNotifyPrefs.isOn(context, it)) }
        }
    }
    var quiet by remember { mutableStateOf(FriendNotifyPrefs.quietNight(context)) }
    var snoozed by remember { mutableStateOf(FriendNotifyPrefs.snoozedToday(context)) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("好友通知") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    "不想收的類型可以關掉。好友邀請一律會通知（今天先安靜、夜間勿擾時除外）。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 12.dp)) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text("今天先安靜", style = MaterialTheme.typography.bodyLarge)
                        Text("今天都不跳好友通知，明天自動恢復", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = snoozed, onCheckedChange = { snoozed = it; FriendNotifyPrefs.setSnoozedToday(context, it) })
                }
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 12.dp)) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text("夜間勿擾", style = MaterialTheme.typography.bodyLarge)
                        Text("晚上 11 點到早上 7 點不跳好友通知，打開 App 還是看得到", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = quiet, onCheckedChange = { quiet = it; FriendNotifyPrefs.setQuietNight(context, it) })
                }
                FriendNotifyKind.entries.forEach { kind ->
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 12.dp)) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(kind.label, style = MaterialTheme.typography.bodyLarge)
                            Text(kind.desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = state[kind] != false,
                            onCheckedChange = { on ->
                                state[kind] = on
                                FriendNotifyPrefs.set(context, kind, on)
                            },
                        )
                    }
                }
                // 在好友卡「⋮」靜音過的好友：集中在這裡，一鍵恢復。
                if (mutedNames.isNotEmpty()) {
                    Text("已靜音的好友", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 16.dp))
                    mutedNames.forEach { (uid, name) ->
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                            Text("🔕 $name", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                            TextButton(onClick = { onUnmute(uid) }) { Text("恢復") }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("好") } },
    )
}
