package app.fitbite.feature.profile

import app.fitbite.core.domain.Bmi
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.fitbite.core.data.WeighIn
import app.fitbite.core.designsystem.component.NumberInputBox
import app.fitbite.core.designsystem.component.PrimaryButton
import app.fitbite.core.designsystem.component.SectionLabel
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

/** 體重紀錄：記錄今天體重（同步更新個人資料）、趨勢線、歷史。 */
@Composable
fun WeightRoute(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: WeightViewModel = viewModel(factory = WeightViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var input by rememberSaveable { mutableStateOf("") }
    val kg = input.toDoubleOrNull()?.takeIf { it in 25.0..300.0 }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 32.dp),
    ) {
        IconButton(onClick = onBack, modifier = Modifier.padding(start = 8.dp, top = 4.dp)) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
        }
        Column(
            modifier = Modifier.padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Text(text = "體重紀錄", style = MaterialTheme.typography.headlineLarge)

            Panel {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            SectionLabel("目前")
                            Text(
                                text = state.latest?.let { "%.1f kg".format(it.kg) } ?: "—",
                                style = MaterialTheme.typography.headlineMedium,
                            )
                        }
                        state.change30?.let { d ->
                            Column(horizontalAlignment = Alignment.End) {
                                SectionLabel("30 天變化")
                                Text(
                                    text = (if (d > 0) "+" else if (d < 0) "−" else "") + "%.1f kg".format(abs(d)),
                                    style = MaterialTheme.typography.headlineMedium,
                                )
                            }
                        }
                    }
                    if (state.history.size >= 2) WeightChart(state.history)
                    val height = state.heightCm
                    val latestKg = state.latest?.kg
                    if (height != null && latestKg != null && height > 0) {
                        val bmi = Bmi.value(latestKg, height)
                        val range = Bmi.healthyRange(height)
                        Text(
                            text = "BMI %.1f · %s\n你身高的健康體重範圍約 %.0f～%.0f kg".format(
                                bmi,
                                Bmi.category(bmi).label,
                                range.start,
                                range.endInclusive,
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    state.tooFast?.let { pace ->
                        Text(
                            text = "最近每週大約少了 %.1f kg（體重的 %.1f%%），比建議的每週 0.5～1%% 快。".format(
                                pace.kgPerWeek,
                                pace.percentPerWeek,
                            ) + "減太快容易流失肌肉、也比較容易復胖，可以吃多一點、慢慢來。",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                NumberInputBox(
                    label = "今天的體重",
                    value = input,
                    onValueChange = { input = it },
                    unit = "kg",
                    placeholder = state.latest?.let { "%.1f".format(it.kg) } ?: "60",
                    isError = input.length >= 2 && kg == null,
                )
                PrimaryButton(
                    text = "記錄",
                    enabled = kg != null,
                    onClick = {
                        kg?.let { viewModel.recordToday(it) }
                        input = ""
                    },
                )
                Text(
                    text = "記錄後會同步更新個人資料，每日熱量目標也會跟著重新計算。體重每天自然會上下 1～2 kg，看趨勢就好。",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (state.history.isNotEmpty()) {
                SectionLabel("歷史")
                Panel {
                    Column {
                        state.history.asReversed().forEachIndexed { i, w ->
                            if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = LocalDate.ofEpochDay(w.epochDay)
                                        .format(DateTimeFormatter.ofPattern("M 月 d 日 EEEE", Locale.TRADITIONAL_CHINESE)),
                                    style = MaterialTheme.typography.bodyLarge,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(text = "%.1f kg".format(w.kg), style = MaterialTheme.typography.titleMedium)
                                IconButton(onClick = { viewModel.delete(w) }) {
                                    Icon(
                                        Icons.Filled.Close,
                                        contentDescription = "刪除這筆",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WeightChart(history: List<WeighIn>) {
    val line = MaterialTheme.colorScheme.secondary
    val first = history.first().epochDay
    val span = (history.last().epochDay - first).coerceAtLeast(1)
    val min = history.minOf { it.kg } - 0.5
    val max = history.maxOf { it.kg } + 0.5
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(120.dp)
            .semantics { contentDescription = "體重趨勢，從 %.1f 到 %.1f 公斤".format(history.first().kg, history.last().kg) },
    ) {
        fun point(w: WeighIn) = Offset(
            x = size.width * (w.epochDay - first) / span,
            y = (size.height * (1 - (w.kg - min) / (max - min))).toFloat(),
        )
        val path = Path()
        history.forEachIndexed { i, w ->
            val p = point(w)
            if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
        }
        drawPath(path, color = line, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
        history.forEach { drawCircle(color = line, radius = 3.dp.toPx(), center = point(it)) }
    }
}
