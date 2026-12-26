package app.fitbite.feature.widget

import app.fitbite.core.model.DayClock
import android.content.Context
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.ActionParameters
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import app.fitbite.core.data.WaterRepository
import app.fitbite.core.domain.Hydration
import java.time.LocalDate

/** 喝水（2×1 起）：今天喝了多少、進度條，按「+1 杯」直接記錄，不用打開 App。 */
class WaterWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val initial = loadWidgetData(context)
        val open = WidgetActions.openIntent(context)
        provideContent {
            WidgetTheme(context, initial) { data ->
                val progress = (data.waterMl.toFloat() / data.waterGoalMl).coerceIn(0f, 1f)
                Column(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .background(WidgetBg)
                        .cornerRadius(24.dp)
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                        .clickable(actionStartActivity(open)),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "今天喝水",
                        style = TextStyle(color = WidgetInkSoft, fontSize = 11.sp),
                        maxLines = 1,
                    )
                    Text(
                        text = "%,d / %,d ml".format(data.waterMl, data.waterGoalMl),
                        style = TextStyle(color = WidgetInk, fontSize = 17.sp, fontWeight = FontWeight.Medium),
                        maxLines = 1,
                    )
                    Spacer(GlanceModifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = progress,
                        modifier = GlanceModifier.fillMaxWidth().height(6.dp),
                        color = WidgetPrimary,
                        backgroundColor = WidgetTrack,
                    )
                    Spacer(GlanceModifier.height(8.dp))
                    Box(
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .background(WidgetPrimary)
                            .cornerRadius(16.dp)
                            .padding(vertical = 6.dp)
                            .clickable(actionRunCallback<AddCupAction>()),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "+1 杯（${Hydration.CUP_ML} ml）",
                            style = TextStyle(color = WidgetOnPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium),
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

/** 小工具上的「+1 杯」。 */
class AddCupAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        WaterRepository.getInstance(context).add(DayClock.today().toEpochDay(), Hydration.CUP_ML)
        markWidgetsStale()
        WaterWidget().update(context, glanceId)
    }
}

class WaterWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = WaterWidget()
}
