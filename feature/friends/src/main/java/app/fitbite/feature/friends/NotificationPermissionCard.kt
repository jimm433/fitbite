package app.fitbite.feature.friends

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilledTonalButton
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

private const val PREFS = "friends_notify"
private const val KEY_DISMISSED = "permission_card_dismissed"

private fun needsPermission(context: Context): Boolean =
    Build.VERSION.SDK_INT >= 33 &&
        context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED

/** 好友功能靠通知才知道有人加油、留言；還沒開通知時提醒一次，可以按「先不要」關掉。 */
@Composable
internal fun NotificationPermissionCard() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences(PREFS, Context.MODE_PRIVATE) }
    var show by remember { mutableStateOf(needsPermission(context) && !prefs.getBoolean(KEY_DISMISSED, false)) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) show = false
    }
    if (!show) return
    FriendsPanel {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("開啟通知，才收得到好友的互動", style = MaterialTheme.typography.titleMedium)
            Text(
                "好友幫你加油、留言、生日祝福、早安叫醒，都是用通知告訴你。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(onClick = { launcher.launch(Manifest.permission.POST_NOTIFICATIONS) }) { Text("開啟通知") }
                TextButton(onClick = {
                    prefs.edit().putBoolean(KEY_DISMISSED, true).apply()
                    show = false
                }) { Text("先不要") }
            }
        }
    }
}
