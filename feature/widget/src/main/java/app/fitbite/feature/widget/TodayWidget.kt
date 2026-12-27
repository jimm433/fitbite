package app.fitbite.feature.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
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
import app.fitbite.core.domain.DailyQuests
import app.fitbite.core.domain.DiaryMath
import androidx.glance.text.TextStyle

/** 桌面小工具：今日剩餘熱量＋夥伴；寬版另外顯示三大營養素。 */
class TodayWidget : GlanceAppWidget() {

    override val sizeMode = SizeMode.Responsive(setOf(SMALL, WIDE, WIDE_TALL))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val data = loadWidgetData(context)
        val launch = WidgetActions.openIntent(context)
        provideContent { WidgetTheme(context, data) { Content(it, launch) } }
    }

    companion object {
        private val SMALL = DpSize(110.dp, 110.dp)
        private val WIDE = DpSize(250.dp, 110.dp)
        private val WIDE_TALL = DpSize(250.dp, 200.dp)

        /** 資料變動後呼叫，重新繪製所有放在桌面上的今日小工具。 */
        suspend fun refresh(context: Context) {
            markWidgetsStale()
            TodayWidget().updateAll(context)
            QuickLogWidget().updateAll(context)
            BuddyWidget().updateAll(context)
            WaterWidget().updateAll(context)
            MiniWidget().updateAll(context)
            BoardWidget().updateAll(context)
        }
    }
}

class TodayWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TodayWidget()
}


@Composable
private fun Content(data: WidgetData, launch: Intent) {
    val wide = LocalSize.current.width >= 250.dp
    val tall = LocalSize.current.height >= 180.dp
    val progress = data.kcalProgress
    val label = data.kcalLabel
    val number = data.kcalNumber
    val mascotDescription = "${data.mascot.nameZh}正在${data.action.labelZh}"

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(WidgetBg)
            .cornerRadius(24.dp)
            .padding(14.dp)
            .clickable(actionStartActivity(launch)),
        contentAlignment = Alignment.Center,
    ) {
        if (wide) {
            // 寬版：左邊夥伴＋剩餘熱量，右邊三大營養素；夠高時下面多一行每日小任務。
            Column(modifier = GlanceModifier.fillMaxWidth()) {
            Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Image(
                    provider = data.mascotImage(),
                    contentDescription = mascotDescription,
                    modifier = GlanceModifier.size(72.dp),
                )
                Spacer(GlanceModifier.width(8.dp))
                Column(modifier = GlanceModifier.defaultWeight()) {
                    Text(text = label, style = TextStyle(color = WidgetInkSoft, fontSize = 12.sp), maxLines = 1)
                    Text(
                        text = number,
                        style = TextStyle(color = WidgetInk, fontSize = 30.sp, fontWeight = FontWeight.Medium),
                        maxLines = 1,
                    )
                    Spacer(GlanceModifier.height(8.dp))
                    if (!data.privacy) Progress(progress)
                    Spacer(GlanceModifier.height(4.dp))
                    Caption(data)
                }
                if (!data.privacy) Spacer(GlanceModifier.width(16.dp))
                if (!data.privacy) Column {
                    MacroLine("蛋白質", DiaryMath.amount(data.consumed.proteinG, data.consumed.partial.protein), data.targetProtein)
                    Spacer(GlanceModifier.height(6.dp))
                    MacroLine("碳水", DiaryMath.amount(data.consumed.carbG, data.consumed.partial.carb), data.targetCarb)
                    Spacer(GlanceModifier.height(6.dp))
                    MacroLine("脂肪", DiaryMath.amount(data.consumed.fatG, data.consumed.partial.fat), data.targetFat)
                }
            }
            if (tall && data.quests.isNotEmpty()) {
                Spacer(GlanceModifier.height(12.dp))
                Text(
                    text = DailyQuests.headline(data.quests),
                    style = TextStyle(color = WidgetInkSoft, fontSize = 12.sp),
                    maxLines = 1,
                )
                Spacer(GlanceModifier.height(4.dp))
                Text(
                    text = data.quests.joinToString("　") { (if (it.done) "✓ " else "○ ") + it.title },
                    style = TextStyle(color = WidgetInk, fontSize = 13.sp),
                    maxLines = 2,
                )
            }
            }
        } else {
            // 2×2：上面夥伴與標籤，數字獨立一行，不會被擠到折行。
            Column(modifier = GlanceModifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        provider = data.mascotImage(),
                        contentDescription = mascotDescription,
                        modifier = GlanceModifier.size(48.dp),
                    )
                    Spacer(GlanceModifier.width(6.dp))
                    Text(text = label, style = TextStyle(color = WidgetInkSoft, fontSize = 13.sp), maxLines = 1)
                }
                Spacer(GlanceModifier.height(4.dp))
                Text(
                    text = number,
                    style = TextStyle(color = WidgetInk, fontSize = 30.sp, fontWeight = FontWeight.Medium),
                    maxLines = 1,
                )
                Spacer(GlanceModifier.height(8.dp))
                if (!data.privacy) Progress(progress)
                Spacer(GlanceModifier.height(6.dp))
                Caption(data)
            }
        }
    }
}

@Composable
private fun Progress(progress: Float) {
    LinearProgressIndicator(
        progress = progress,
        modifier = GlanceModifier.fillMaxWidth().height(6.dp),
        color = WidgetPrimary,
        backgroundColor = WidgetTrack,
    )
}

@Composable
private fun Caption(data: WidgetData) {
    Text(
        text = when {
            !data.hasProfile -> "點一下開始"
            data.privacy -> "點一下看今天"
            else -> "%,d / %,d 大卡".format(data.consumed.kcal, data.targetKcal)
        },
        style = TextStyle(color = WidgetInkSoft, fontSize = 11.sp),
        maxLines = 1,
    )
}

@Composable
private fun MacroLine(label: String, value: String, target: Int) {
    Column {
        Text(text = label, style = TextStyle(color = WidgetInkSoft, fontSize = 11.sp))
        Text(text = "$value / $target g", style = TextStyle(color = WidgetInk, fontSize = 13.sp, fontWeight = FontWeight.Medium))
    }
}
