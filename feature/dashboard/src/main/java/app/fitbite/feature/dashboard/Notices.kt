package app.fitbite.feature.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.fitbite.core.designsystem.component.GroupCard
import app.fitbite.core.domain.TargetAdjust

/** 連續幾天吃太少的溫和提醒，不責備、不談體重。 */
@Composable
internal fun LowIntakeCard(averageKcal: Int, onDismiss: () -> Unit, onStopFasting: (() -> Unit)? = null) {
    GroupCard {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("最近吃得有點少，還好嗎？", style = MaterialTheme.typography.titleMedium)
            Text(
                "這 3 天平均約 $averageKcal 大卡，比身體每天需要的少。今天多加一份主食或豆魚蛋肉吧。" +
                    (if (onStopFasting != null) "斷食先停一下，三餐都吃到比較好。" else "") +
                    "如果是沒胃口或身體不舒服，建議找醫師或營養師聊聊。",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(modifier = Modifier.align(Alignment.End)) {
                TextButton(onClick = onDismiss) { Text("知道了") }
                if (onStopFasting != null) TextButton(onClick = onStopFasting) { Text("先關掉斷食") }
            }
        }
    }
}

/** 每週目標調整建議，同意才會改。 */
@Composable
internal fun AdjustCard(proposal: TargetAdjust.Proposal, currentKcal: Int, onAnswer: (TargetAdjust.Proposal, Boolean) -> Unit) {
    GroupCard {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("要調整每日目標嗎？", style = MaterialTheme.typography.titleMedium)
            Text(
                "${proposal.reason}。建議從 $currentKcal 改成 ${proposal.newKcal} 大卡，下週再看看。",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(modifier = Modifier.align(Alignment.End)) {
                TextButton(onClick = { onAnswer(proposal, false) }) { Text("先不用") }
                TextButton(onClick = { onAnswer(proposal, true) }) { Text("調整") }
            }
        }
    }
}
