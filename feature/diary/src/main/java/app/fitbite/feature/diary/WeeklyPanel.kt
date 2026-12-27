package app.fitbite.feature.diary

import app.fitbite.core.designsystem.component.ThinBar
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.fitbite.core.designsystem.component.SectionLabel
import app.fitbite.core.designsystem.component.SegmentedSelector
import app.fitbite.core.domain.WeeklyReport
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.max

/** 近 7／30／90 天熱量長條圖：虛線為目標，落在目標範圍內的長條用主色。 */
@Composable
internal fun WeeklyPanel(week: WeeklyReport.Summary, targetKcal: Int, onLengthChange: (Int) -> Unit = {}) {
    val length = week.days.size
    // 90 天改成每週平均一根長條。
    val bars = if (length > 31) WeeklyReport.weeklyBars(week.days) else week.days
    val sage = app.fitbite.core.designsystem.theme.LocalBrandPalette.current.heroRing
    val muted = MaterialTheme.colorScheme.surfaceContainerHigh
    val over = MaterialTheme.colorScheme.onSurfaceVariant
    val line = MaterialTheme.colorScheme.outline
    val maxKcal = max(bars.maxOf { it.kcal }, (targetKcal * 1.2).toInt()).coerceAtLeast(1)

    Panel {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            SegmentedSelector(
                options = listOf(7 to "近 7 天", 30 to "30 天", 90 to "90 天"),
                selected = length,
                onSelect = onLengthChange,
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    // 今天還沒吃完，不算進平均；說清楚才不會覺得數字怪。
                    val today = app.fitbite.core.model.DayClock.today().toEpochDay()
                    SectionLabel(if (week.loggedDays > 1 && week.days.any { it.epochDay == today && it.logged }) "平均（不含今天）" else "平均")
                    Text(
                        text = week.averageKcal?.let { "%,d 大卡".format(it) } ?: "還沒有紀錄",
                        style = MaterialTheme.typography.titleLarge,
                    )
                }
                Column(horizontalAlignment = androidx.compose.ui.Alignment.End) {
                    SectionLabel("在目標範圍內")
                    Text(text = "${week.daysInRange} / $length 天", style = MaterialTheme.typography.titleLarge)
                }
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
                    .semantics {
                        contentDescription = bars.joinToString("，") { "${shortDate(it.epochDay)} ${it.kcal} 大卡" }
                    },
            ) {
                val slot = size.width / bars.size
                val barWidth = slot * if (length > 7) 0.6f else 0.5f
                bars.forEachIndexed { i, day ->
                    val h = size.height * day.kcal / maxKcal
                    val ratio = day.kcal.toDouble() / targetKcal
                    val color = when {
                        !day.logged -> muted
                        ratio > WeeklyReport.HIGH -> over
                        else -> sage
                    }
                    val barH = if (day.logged) max(h, 4f) else 4f
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(slot * i + (slot - barWidth) / 2, size.height - barH),
                        size = Size(barWidth, barH),
                        cornerRadius = CornerRadius(barWidth / 3),
                    )
                }
                val y = size.height - size.height * targetKcal / maxKcal
                drawLine(
                    color = line,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f)),
                )
            }
            if (length > 31) {
                Text(
                    text = "每根長條是一週的平均",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (length <= 7) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    week.days.forEach { day ->
                        Text(
                            text = weekday(day.epochDay),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            } else {
                // 30 天時只標頭、中、尾三個日期，避免擠在一起。
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    listOf(0, length / 2, length - 1).forEach { i ->
                        Text(
                            text = shortDate(week.days[i].epochDay),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            if (week.daysTooLow > 0) {
                Text(
                    text = "有 ${week.daysTooLow} 天吃得比目標少很多。吃太少會讓身體更難瘦，記得吃飽喔。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private fun weekday(epochDay: Long): String =
    LocalDate.ofEpochDay(epochDay).dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.TRADITIONAL_CHINESE)

private fun shortDate(epochDay: Long): String = LocalDate.ofEpochDay(epochDay).let { "${it.monthValue}/${it.dayOfMonth}" }

/** 報表期間最常吃的食物：只列次數，不評好壞。 */
@Composable
internal fun TopFoodsPanel(items: List<app.fitbite.core.domain.TopFoods.Item>, days: Int) {
    Panel {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionLabel("近 $days 天最常吃")
            items.forEachIndexed { i, item ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("${i + 1}. ${item.name}", style = MaterialTheme.typography.bodyLarge)
                    Text(
                        "${item.times} 次",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

/** 報表期間的營養素平均（跟目標比）與三餐熱量分布；提醒只往「吃夠」的方向。 */
@Composable
internal fun NutritionPanel(summary: app.fitbite.core.domain.NutritionReport.Summary, days: Int) {
    Panel {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionLabel("近 $days 天營養素（有記錄的 ${summary.loggedDays} 天平均）")
            summary.macros.forEach { m ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(m.label, style = MaterialTheme.typography.bodyLarge)
                        Text(
                            "${app.fitbite.core.domain.DiaryMath.amount(m.averageG, m.partial)} / ${m.targetG} g",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    ThinBar(m.percent / 100f)
                }
            }
            if (summary.missingMacros > 0) {
                Text(
                    text = "有 ${summary.missingMacros} 筆營養素不齊，實際會再多一點。點那筆紀錄可以補填。",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            SectionLabel("三餐熱量分布（平均大卡）")
            Row(modifier = Modifier.fillMaxWidth()) {
                summary.meals.forEach { s ->
                    Column(modifier = Modifier.weight(1f), horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally) {
                        Text("${s.percent}%", style = MaterialTheme.typography.titleMedium)
                        Text(
                            s.meal.labelZh,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            "%,d".format(s.averageKcal),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            summary.tips.forEach { tip ->
                Text(
                    text = tip,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** 報表期間的喝水與步數平均。 */
@Composable
internal fun HabitsPanel(habits: app.fitbite.core.domain.HabitReport.Summary, days: Int) {
    Panel {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionLabel("近 $days 天喝水與步數（有資料的日子平均）")
            habits.waterAverageMl?.let { HabitLine("每天喝水", "%,d ml".format(it), "達標 ${habits.waterGoalDays} 天") }
            habits.stepsAverage?.let { HabitLine("每天步數", "%,d 步".format(it), "最多 %,d 步".format(habits.stepsBest ?: it)) }
        }
    }
}

@Composable
private fun HabitLine(label: String, value: String, note: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyLarge)
        Column(horizontalAlignment = androidx.compose.ui.Alignment.End) {
            Text(value, style = MaterialTheme.typography.titleMedium)
            Text(note, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
