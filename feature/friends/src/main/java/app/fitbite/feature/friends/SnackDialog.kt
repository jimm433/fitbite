package app.fitbite.feature.friends

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.fitbite.core.domain.PetSnack

/** 挑一份小點心送給好友的夥伴（每天一次，只是好玩的互動）。 */
@Composable
internal fun SnackDialog(
    friendName: String,
    alreadySent: Boolean,
    onDismiss: () -> Unit,
    onPick: (PetSnack) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("送點心給 $friendName 的夥伴") },
        text = {
            Column {
                if (alreadySent) {
                    Text(
                        "今天已經送過點心了，明天再來餵牠吧。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    Text(
                        "夥伴收到會抱著點心開心一下，跟飲食紀錄無關。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                    PetSnack.entries.forEach { snack ->
                        Text(
                            snack.display,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onPick(snack) }
                                .padding(vertical = 12.dp),
                        )
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(if (alreadySent) "好" else "取消") } },
    )
}
