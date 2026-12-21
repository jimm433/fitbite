package app.fitbite.feature.friends

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

/** 「我們的小檔案」：你和這位好友一路走來的點滴。 */
@Composable
internal fun MemoriesDialog(
    friendName: String,
    lines: List<String>,
    onDismiss: () -> Unit,
    onChat: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("你和 $friendName") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                lines.forEach { Text(it, style = MaterialTheme.typography.bodyLarge) }
            }
        },
        confirmButton = { TextButton(onClick = onChat) { Text("去聊聊") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("關閉") } },
    )
}
