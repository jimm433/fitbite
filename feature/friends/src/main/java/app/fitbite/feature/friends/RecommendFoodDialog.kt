package app.fitbite.feature.friends

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.fitbite.core.model.DiaryEntry

/** 從最近吃過的食物挑一道推薦給好友（只送名稱，不送熱量）。 */
@Composable
internal fun RecommendFoodDialog(
    friendName: String,
    foods: List<DiaryEntry>,
    onDismiss: () -> Unit,
    onPick: (DiaryEntry) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("推薦食物給 $friendName") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                if (foods.isEmpty()) {
                    Text(
                        "先記錄幾餐，最近吃過的食物會出現在這裡。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    Text(
                        "朋友只會看到食物名稱，看不到熱量。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                    foods.distinctBy { it.name }.forEach { entry ->
                        Text(
                            entry.name,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onPick(entry) }
                                .padding(vertical = 12.dp),
                        )
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
}
