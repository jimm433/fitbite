package app.fitbite.feature.diary

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.fitbite.core.designsystem.component.NumberInputBox
import app.fitbite.core.designsystem.component.SectionLabel
import app.fitbite.core.domain.Spending

/** 飲食花費：今天花了多少、期間合計與每日預算。 */
@Composable
internal fun SpendingPanel(
    summary: Spending.Summary?,
    todaySpent: Int?,
    dailyBudget: Int?,
    days: Int,
    onBudgetChange: (Int?) -> Unit,
) {
    var editing by remember { mutableStateOf(false) }
    if (editing) {
        BudgetDialog(dailyBudget, onDismiss = { editing = false }) {
            onBudgetChange(it)
            editing = false
        }
    }
    Panel {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SectionLabel("飲食花費", modifier = Modifier.weight(1f))
                TextButton(onClick = { editing = true }) {
                    Text(if (dailyBudget == null) "設定每日預算" else "預算 $dailyBudget 元／天")
                }
            }
            if (summary == null && todaySpent == null) {
                Text(
                    "記錄食物時填上花費，這裡就會幫你加總。已經記的，點那筆紀錄也能補填。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                return@Column
            }
            val spent = todaySpent ?: 0
            Text(
                text = when {
                    dailyBudget == null -> "這天花了 %,d 元".format(spent)
                    spent <= dailyBudget -> "這天花了 %,d 元，預算還有 %,d 元".format(spent, dailyBudget - spent)
                    else -> "這天花了 %,d 元，比預算多 %,d 元".format(spent, spent - dailyBudget)
                },
                style = MaterialTheme.typography.titleMedium,
            )
            if (dailyBudget != null) {
                LinearProgressIndicator(
                    progress = { (spent.toFloat() / dailyBudget).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            summary?.let { s ->
                Text(
                    text = "近 $days 天共 %,d 元，平均每天 %,d 元（有記花費的 ${s.daysWithPrice} 天）".format(s.total, s.averagePerDay) +
                        if (dailyBudget != null && s.daysOverBudget > 0) "，${s.daysOverBudget} 天超過預算" else "",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = s.byMeal.joinToString(" · ") { (meal, amount) -> "${meal.labelZh} %,d".format(amount) },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun BudgetDialog(current: Int?, onDismiss: () -> Unit, onSave: (Int?) -> Unit) {
    var text by remember { mutableStateOf(current?.toString().orEmpty()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("每日飲食預算") },
        text = {
            NumberInputBox(label = "每天大約", value = text, onValueChange = { text = it }, unit = "元", placeholder = "300")
        },
        confirmButton = { TextButton(onClick = { onSave(text.toPrice()) }) { Text("儲存") } },
        dismissButton = { TextButton(onClick = { if (current == null) onDismiss() else onSave(null) }) { Text(if (current == null) "取消" else "不設預算") } },
    )
}
