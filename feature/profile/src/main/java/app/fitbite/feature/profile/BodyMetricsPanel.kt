package app.fitbite.feature.profile

import app.fitbite.core.model.DayClock
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.fitbite.core.data.BodyMetric
import app.fitbite.core.data.BodyMetricRepository
import app.fitbite.core.data.WeighIn
import app.fitbite.core.designsystem.component.NumberInputBox
import app.fitbite.core.designsystem.component.SectionLabel
import app.fitbite.core.designsystem.component.SegmentedSelector
import kotlinx.coroutines.launch
import java.time.LocalDate
import kotlin.math.abs

/** 體重頁裡的體脂與腰圍：想記再記，和體重分開。 */
@Composable
internal fun BodyMetricsPanel() {
    val context = LocalContext.current
    val repository = remember { BodyMetricRepository.getInstance(context) }
    val all by remember { repository.history(DayClock.today().toEpochDay() - 180) }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val scope = rememberCoroutineScope()
    var metric by rememberSaveable { mutableStateOf(BodyMetric.BODY_FAT) }
    var input by rememberSaveable { mutableStateOf("") }
    val value = input.toDoubleOrNull()?.takeIf { it in metric.range }
    val history = all.filter { it.metric == metric }

    Panel {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionLabel("體脂與腰圍")
            SegmentedSelector(
                options = BodyMetric.entries.map { it to it.labelZh },
                selected = metric,
                onSelect = {
                    metric = it
                    input = ""
                },
            )
            val latest = history.lastOrNull()
            if (latest != null) {
                val diff = latest.value - history.first().value
                Text(
                    text = "最近 %.1f %s".format(latest.value, metric.unit) +
                        if (history.size >= 2) "，半年內%s".format(
                            when {
                                abs(diff) < 0.05 -> "沒有變化"
                                diff < 0 -> "少了 %.1f".format(-diff)
                                else -> "多了 %.1f".format(diff)
                            },
                        ) else "",
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            if (history.size >= 2) WeightChart(history.map { WeighIn(it.epochDay, it.value) }, metric.labelZh, metric.unit)
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumberInputBox(
                    label = "今天的${metric.labelZh}",
                    value = input,
                    onValueChange = { input = it },
                    unit = metric.unit,
                    placeholder = latest?.let { "%.1f".format(it.value) } ?: if (metric == BodyMetric.WAIST) "80" else "25",
                    isError = input.length >= 2 && value == null,
                    modifier = Modifier.weight(1f),
                )
                TextButton(
                    enabled = value != null,
                    onClick = {
                        value?.let { v -> scope.launch { repository.record(DayClock.today().toEpochDay(), metric, v) } }
                        input = ""
                    },
                ) { Text("記錄") }
            }
            history.asReversed().take(5).forEach { e ->
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    val d = LocalDate.ofEpochDay(e.epochDay)
                    Text("${d.monthValue} 月 ${d.dayOfMonth} 日", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    Text("%.1f %s".format(e.value, e.metric.unit), style = MaterialTheme.typography.bodyMedium)
                    IconButton(onClick = { scope.launch { repository.delete(e) } }) {
                        Icon(Icons.Filled.Close, contentDescription = "刪除這筆", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}
