package app.fitbite.feature.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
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
import androidx.glance.color.ColorProvider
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
import app.fitbite.core.data.DiaryRepository
import app.fitbite.core.data.MascotRepository
import app.fitbite.core.data.ProfileRepository
import app.fitbite.core.domain.DiaryMath
import app.fitbite.core.domain.MascotMood
import app.fitbite.core.domain.NutritionCalculator
import app.fitbite.core.mascot.mascotFrames
import app.fitbite.core.model.Mascot
import app.fitbite.core.model.MascotAction
import kotlinx.coroutines.flow.first
import java.time.LocalDateTime
import java.time.Year

/** 桌面小工具：今日剩餘熱量＋夥伴；寬版另外顯示三大營養素。 */
class TodayWidget : GlanceAppWidget() {

    override val sizeMode = SizeMode.Responsive(setOf(SMALL, WIDE))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val data = load(context)
        val launch = context.packageManager.getLaunchIntentForPackage(context.packageName)
            ?: Intent(Intent.ACTION_MAIN).setPackage(context.packageName)
        provideContent { Content(data, launch) }
    }

    private suspend fun load(context: Context): WidgetData {
        val now = LocalDateTime.now()
        val settings = ProfileRepository.getInstance(context).profile.first()
        val pref = MascotRepository.getInstance(context).preference.first()
        val entries = DiaryRepository.getInstance(context).entriesFor(now.toLocalDate().toEpochDay()).first()
        val totals = DiaryMath.totals(entries)
        val target = settings?.let { NutritionCalculator.dailyTarget(it.toUserProfile(Year.now().value)) }
        val mood = MascotMood.pick(now.hour, totals.kcal, target?.kcal ?: 0)
        return WidgetData(
            hasProfile = settings != null,
            consumed = totals,
            targetKcal = target?.kcal ?: 0,
            targetProtein = target?.proteinG ?: 0,
            targetCarb = target?.carbG ?: 0,
            targetFat = target?.fatG ?: 0,
            mascot = pref.mascot,
            action = mood.action,
        )
    }

    companion object {
        private val SMALL = DpSize(110.dp, 110.dp)
        private val WIDE = DpSize(250.dp, 110.dp)

        /** 資料變動後呼叫，重新繪製所有放在桌面上的今日小工具。 */
        suspend fun refresh(context: Context) = TodayWidget().updateAll(context)
    }
}

class TodayWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TodayWidget()
}

private data class WidgetData(
    val hasProfile: Boolean,
    val consumed: DiaryMath.Totals,
    val targetKcal: Int,
    val targetProtein: Int,
    val targetCarb: Int,
    val targetFat: Int,
    val mascot: Mascot,
    val action: MascotAction,
)

private val Bg = ColorProvider(day = Color(0xFFFFFFFF), night = Color(0xFF161819))
private val Ink = ColorProvider(day = Color(0xFF141617), night = Color(0xFFF2F2EF))
private val InkSoft = ColorProvider(day = Color(0xFF5E6468), night = Color(0xFFA7ADB1))
private val Track = ColorProvider(day = Color(0xFFE4E6E2), night = Color(0xFF26292C))
private val Sage = ColorProvider(day = Color(0xFF5F7F6A), night = Color(0xFF9CB8A5))

@Composable
private fun Content(data: WidgetData, launch: Intent) {
    val wide = LocalSize.current.width >= 250.dp
    // 動作畫格挑中間那張，姿勢通常最明顯。
    val frames = mascotFrames(data.mascot, data.action)
    val frame = frames[frames.size / 2].resId
    val remaining = data.targetKcal - data.consumed.kcal
    val progress = if (data.targetKcal <= 0) 0f else (data.consumed.kcal.toFloat() / data.targetKcal).coerceIn(0f, 1f)
    val label = when {
        !data.hasProfile -> "先完成設定"
        remaining >= 0 -> "還可以吃"
        else -> "已超過"
    }
    val number = if (data.hasProfile) "%,d".format(kotlin.math.abs(remaining)) else "—"
    val mascotDescription = "${data.mascot.nameZh}正在${data.action.labelZh}"

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(Bg)
            .cornerRadius(24.dp)
            .padding(14.dp)
            .clickable(actionStartActivity(launch)),
        contentAlignment = Alignment.Center,
    ) {
        if (wide) {
            // 寬版：左邊夥伴＋剩餘熱量，右邊三大營養素。
            Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Image(
                    provider = ImageProvider(frame),
                    contentDescription = mascotDescription,
                    modifier = GlanceModifier.size(72.dp),
                )
                Spacer(GlanceModifier.width(8.dp))
                Column(modifier = GlanceModifier.defaultWeight()) {
                    Text(text = label, style = TextStyle(color = InkSoft, fontSize = 12.sp), maxLines = 1)
                    Text(
                        text = number,
                        style = TextStyle(color = Ink, fontSize = 30.sp, fontWeight = FontWeight.Medium),
                        maxLines = 1,
                    )
                    Spacer(GlanceModifier.height(8.dp))
                    Progress(progress)
                    Spacer(GlanceModifier.height(4.dp))
                    Caption(data)
                }
                Spacer(GlanceModifier.width(16.dp))
                Column {
                    MacroLine("蛋白質", data.consumed.proteinG, data.targetProtein)
                    Spacer(GlanceModifier.height(6.dp))
                    MacroLine("碳水", data.consumed.carbG, data.targetCarb)
                    Spacer(GlanceModifier.height(6.dp))
                    MacroLine("脂肪", data.consumed.fatG, data.targetFat)
                }
            }
        } else {
            // 2×2：上面夥伴與標籤，數字獨立一行，不會被擠到折行。
            Column(modifier = GlanceModifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        provider = ImageProvider(frame),
                        contentDescription = mascotDescription,
                        modifier = GlanceModifier.size(48.dp),
                    )
                    Spacer(GlanceModifier.width(6.dp))
                    Text(text = label, style = TextStyle(color = InkSoft, fontSize = 13.sp), maxLines = 1)
                }
                Spacer(GlanceModifier.height(4.dp))
                Text(
                    text = number,
                    style = TextStyle(color = Ink, fontSize = 30.sp, fontWeight = FontWeight.Medium),
                    maxLines = 1,
                )
                Spacer(GlanceModifier.height(8.dp))
                Progress(progress)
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
        color = Sage,
        backgroundColor = Track,
    )
}

@Composable
private fun Caption(data: WidgetData) {
    Text(
        text = "${data.consumed.kcal} / ${data.targetKcal} 大卡",
        style = TextStyle(color = InkSoft, fontSize = 11.sp),
        maxLines = 1,
    )
}

@Composable
private fun MacroLine(label: String, value: Int, target: Int) {
    Column {
        Text(text = label, style = TextStyle(color = InkSoft, fontSize = 11.sp))
        Text(text = "$value / $target g", style = TextStyle(color = Ink, fontSize = 13.sp, fontWeight = FontWeight.Medium))
    }
}
