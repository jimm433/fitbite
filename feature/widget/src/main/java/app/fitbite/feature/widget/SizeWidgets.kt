package app.fitbite.feature.widget

import app.fitbite.core.model.DayClock
import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.action.Action
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import app.fitbite.core.domain.DailyQuests
import app.fitbite.core.domain.DiaryMath

/** 迷你（1×1）：夥伴＋剩餘熱量。 */
class MiniWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val initial = loadWidgetData(context)
        val open = WidgetActions.openIntent(context)
        provideContent {
            WidgetTheme(context, initial) { data ->
                Column(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .background(WidgetBg)
                        .cornerRadius(20.dp)
                        .padding(4.dp)
                        .clickable(actionStartActivity(open)),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Image(
                        provider = data.mascotImage(),
                        contentDescription = "${data.kcalLabel} ${data.kcalNumber}",
                        modifier = GlanceModifier.defaultWeight().fillMaxWidth(),
                    )
                    Text(
                        text = data.kcalNumber,
                        style = TextStyle(color = WidgetInk, fontSize = 13.sp, fontWeight = FontWeight.Medium),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

class MiniWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = MiniWidget()
}

/** 今天總覽（4×4）：熱量、營養素、喝水、三餐與快速按鈕。 */
class BoardWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val initial = loadWidgetData(context)
        val open = WidgetActions.openIntent(context)
        val search = WidgetActions.openIntent(context, "search")
        val diary = WidgetActions.openIntent(context, "diary")
        provideContent {
            WidgetTheme(context, initial) { data ->
                Column(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .background(WidgetBg)
                        .cornerRadius(24.dp)
                        .padding(16.dp)
                        .clickable(actionStartActivity(open)),
                ) {
                    // Glance 每一層最多放 10 個，超過的會直接不見，所以分成幾塊。
                    Column(modifier = GlanceModifier.fillMaxWidth().defaultWeight()) {
                        Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Image(
                                provider = data.mascotImage(),
                                contentDescription = "${data.mascot.nameZh}正在${data.action.labelZh}",
                                modifier = GlanceModifier.size(76.dp),
                            )
                            Spacer(GlanceModifier.width(10.dp))
                            Column(modifier = GlanceModifier.defaultWeight()) {
                                Soft(data.kcalLabel)
                                Text(
                                    text = data.kcalNumber,
                                    style = TextStyle(color = WidgetInk, fontSize = 30.sp, fontWeight = FontWeight.Medium),
                                    maxLines = 1,
                                )
                                Soft(data.message, maxLines = 2)
                            }
                        }
                        Column(modifier = GlanceModifier.fillMaxWidth()) {
                            Spacer(GlanceModifier.height(10.dp))
                            if (!data.privacy) {
                                Bar(data.kcalProgress)
                                Spacer(GlanceModifier.height(10.dp))
                                Row(modifier = GlanceModifier.fillMaxWidth()) {
                                    MacroCell("蛋白質", DiaryMath.amount(data.consumed.proteinG, data.consumed.partial.protein), data.targetProtein, GlanceModifier.defaultWeight())
                                    MacroCell("碳水", DiaryMath.amount(data.consumed.carbG, data.consumed.partial.carb), data.targetCarb, GlanceModifier.defaultWeight())
                                    MacroCell("脂肪", DiaryMath.amount(data.consumed.fatG, data.consumed.partial.fat), data.targetFat, GlanceModifier.defaultWeight())
                                }
                                Spacer(GlanceModifier.height(10.dp))
                            }
                        }
                        Column(modifier = GlanceModifier.fillMaxWidth()) {
                            Soft("喝水 %,d / %,d ml".format(data.waterMl, data.waterGoalMl))
                            Spacer(GlanceModifier.height(4.dp))
                            Bar((data.waterMl.toFloat() / data.waterGoalMl).coerceIn(0f, 1f))
                            if (data.quests.isNotEmpty()) {
                                Spacer(GlanceModifier.height(10.dp))
                                Soft(DailyQuests.headline(data.quests))
                                Text(
                                    text = data.quests.joinToString("　") { (if (it.done) "✓ " else "○ ") + it.title },
                                    style = TextStyle(color = WidgetInk, fontSize = 13.sp),
                                    maxLines = 2,
                                )
                            }
                        }
                    }
                    Spacer(GlanceModifier.height(8.dp))
                    Row(modifier = GlanceModifier.fillMaxWidth()) {
                        Button("搜尋食物", true, actionStartActivity(search), GlanceModifier.defaultWeight())
                        Spacer(GlanceModifier.width(8.dp))
                        Button("今天紀錄", false, actionStartActivity(diary), GlanceModifier.defaultWeight())
                        Spacer(GlanceModifier.width(8.dp))
                        Button("+1 杯水", false, actionRunCallback<BoardAddCupAction>(), GlanceModifier.defaultWeight())
                    }
                }
            }
        }
    }
}

/** 總覽小工具上的「+1 杯水」。 */
class BoardAddCupAction : androidx.glance.appwidget.action.ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: androidx.glance.action.ActionParameters,
    ) {
        app.fitbite.core.data.WaterRepository.getInstance(context)
            .add(DayClock.today().toEpochDay(), app.fitbite.core.domain.Hydration.CUP_ML)
        markWidgetsStale()
        BoardWidget().update(context, glanceId)
    }
}

class BoardWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = BoardWidget()
}

@Composable
private fun Soft(text: String, maxLines: Int = 1) {
    Text(text = text, style = TextStyle(color = WidgetInkSoft, fontSize = 12.sp), maxLines = maxLines)
}

@Composable
private fun Bar(progress: Float) {
    LinearProgressIndicator(
        progress = progress,
        modifier = GlanceModifier.fillMaxWidth().height(6.dp),
        color = WidgetPrimary,
        backgroundColor = WidgetTrack,
    )
}

@Composable
private fun MacroCell(label: String, value: String, target: Int, modifier: GlanceModifier) {
    Column(modifier = modifier) {
        Soft(label)
        Text(
            text = "$value / $target g",
            style = TextStyle(color = WidgetInk, fontSize = 13.sp, fontWeight = FontWeight.Medium),
            maxLines = 1,
        )
    }
}

@Composable
private fun Button(text: String, filled: Boolean, action: Action, modifier: GlanceModifier) {
    Box(
        modifier = modifier
            .background(if (filled) WidgetPrimary else WidgetPrimaryContainer)
            .cornerRadius(16.dp)
            .padding(vertical = 9.dp)
            .clickable(action),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = TextStyle(color = if (filled) WidgetOnPrimary else WidgetOnPrimaryContainer, fontSize = 13.sp, fontWeight = FontWeight.Medium),
            maxLines = 1,
        )
    }
}
