package app.fitbite.feature.friends

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import app.fitbite.core.designsystem.theme.LocalBrandPalette

/** 「我們的小檔案」：你和這位好友一路走來的點滴。 */
@Composable
internal fun MemoriesDialog(
    friendName: String,
    lines: List<String>,
    onDismiss: () -> Unit,
    onChat: () -> Unit,
    calendar: List<List<Boolean?>> = emptyList(),
    onShare: (() -> Unit)? = null,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("你和 $friendName") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                lines.forEach { Text(it, style = MaterialTheme.typography.bodyLarge) }
                if (calendar.isNotEmpty()) DuoCalendarGrid(calendar)
                onShare?.let { TextButton(onClick = it) { Text("分享給對方") } }
            }
        },
        confirmButton = { TextButton(onClick = onChat) { Text("去聊聊") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("關閉") } },
    )
}

/** 最近 4 週一起記錄的小日曆：實心珊瑚色 = 兩人都有記錄。 */
@Composable
private fun DuoCalendarGrid(weeks: List<List<Boolean?>>) {
    val brand = LocalBrandPalette.current
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            "最近 4 週一起記錄",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("一", "二", "三", "四", "五", "六", "日").forEach {
                Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) {
                    Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        weeks.forEach { week ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                week.forEach { both ->
                    val color = when (both) {
                        true -> brand.heroRing
                        false -> brand.heroRingTrack
                        null -> Color.Transparent
                    }
                    Box(Modifier.size(24.dp).background(color, CircleShape))
                }
            }
        }
    }
}
