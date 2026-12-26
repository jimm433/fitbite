package app.fitbite.feature.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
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
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle

/** 快速記錄（4×1 起）：左邊剩餘熱量，右邊「搜尋食物」「今天紀錄」兩顆按鈕。 */
class QuickLogWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val initial = loadWidgetData(context)
        val search = WidgetActions.openIntent(context, "search")
        val diary = WidgetActions.openIntent(context, "diary")
        provideContent {
            WidgetTheme(context, initial) { data ->
                Row(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .background(WidgetBg)
                        .cornerRadius(24.dp)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Image(
                        provider = data.mascotImage(),
                        contentDescription = null,
                        modifier = GlanceModifier.size(44.dp),
                    )
                    Spacer(GlanceModifier.width(6.dp))
                    Column(modifier = GlanceModifier.defaultWeight()) {
                        Text(
                            text = data.kcalLabel,
                            style = TextStyle(color = WidgetInkSoft, fontSize = 11.sp),
                            maxLines = 1,
                        )
                        Text(
                            text = data.kcalNumber,
                            style = TextStyle(color = WidgetInk, fontSize = 20.sp, fontWeight = FontWeight.Medium),
                            maxLines = 1,
                        )
                    }
                    Pill(text = "搜尋食物", filled = true, modifier = GlanceModifier.clickable(actionStartActivity(search)))
                    Spacer(GlanceModifier.width(6.dp))
                    Pill(text = "今天紀錄", filled = false, modifier = GlanceModifier.clickable(actionStartActivity(diary)))
                }
            }
        }
    }
}

@Composable
private fun Pill(text: String, filled: Boolean, modifier: GlanceModifier) {
    Box(
        modifier = modifier
            .background(if (filled) WidgetPrimary else WidgetPrimaryContainer)
            .cornerRadius(16.dp)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = TextStyle(
                color = if (filled) WidgetOnPrimary else WidgetOnPrimaryContainer,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
            ),
            maxLines = 1,
        )
    }
}

class QuickLogWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = QuickLogWidget()
}

/** 夥伴（2×2 起）：大大的夥伴、一句話、連續記錄天數。 */
class BuddyWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val initial = loadWidgetData(context)
        val open = WidgetActions.openIntent(context)
        provideContent {
            WidgetTheme(context, initial) { data ->
                Column(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .background(WidgetBg)
                        .cornerRadius(24.dp)
                        .padding(12.dp)
                        .clickable(actionStartActivity(open)),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Image(
                        provider = data.mascotImage(),
                        contentDescription = "${data.mascot.nameZh}正在${data.action.labelZh}",
                        modifier = GlanceModifier.defaultWeight().fillMaxWidth(),
                    )
                    Text(
                        text = data.message,
                        style = TextStyle(color = WidgetInk, fontSize = 12.sp, textAlign = TextAlign.Center),
                        maxLines = 2,
                    )
                    if (data.streakDays > 0) {
                        Spacer(GlanceModifier.height(4.dp))
                        Text(
                            text = "連續記錄 ${data.streakDays} 天",
                            style = TextStyle(color = WidgetInkSoft, fontSize = 11.sp),
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

class BuddyWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = BuddyWidget()
}
