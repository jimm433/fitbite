package app.fitbite.feature.dashboard

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import app.fitbite.core.designsystem.component.FitIcon
import app.fitbite.core.designsystem.component.FitIcons
import app.fitbite.core.designsystem.theme.LocalBrandPalette
import app.fitbite.core.domain.Fasting
import app.fitbite.core.domain.Fasting.Phase

/** 首頁的一行：還有多久可以吃。只有打開斷食時間的人看得到，點了看整天的時鐘。 */
@Composable
internal fun FastingStrip(now: Fasting.Now, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val (title, text) = when (now.phase) {
        Phase.EATING -> "還有 ${Fasting.duration(now.minutesLeft)}可以吃" to "吃到 ${Fasting.clock(now.until)}"
        Phase.FASTING -> "再 ${Fasting.duration(now.minutesLeft)}可以吃" to "${Fasting.clock(now.until)} 開始，餓了可以先吃"
        Phase.RESTING -> "這次先不斷食" to "想吃就吃，${Fasting.clock(now.until)} 再照常開始"
    }
    Surface(
        onClick = onOpen,
        shape = MaterialTheme.shapes.medium,
        color = colors.surfaceContainer,
        contentColor = colors.onSurface,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val ring = LocalBrandPalette.current.heroRing
            val track = colors.onSurface.copy(alpha = 0.12f)
            Box(contentAlignment = Alignment.Center) {
                Canvas(Modifier.size(40.dp)) {
                    val w = 4.dp.toPx()
                    val box = Size(size.width - w, size.height - w)
                    drawArc(track, 0f, 360f, false, Offset(w / 2, w / 2), box, style = Stroke(w))
                    // 剩下多少就留多少，時間到剛好走完。
                    if (now.phase != Phase.RESTING) {
                        drawArc(ring, -90f, 360f * (1f - now.fraction), false, Offset(w / 2, w / 2), box, style = Stroke(w, cap = StrokeCap.Round))
                    }
                }
                FitIcon(if (now.phase == Phase.FASTING) FitIcons.Moon else FitIcons.ForkKnife, Modifier.size(18.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(text, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
            }
            FitIcon(FitIcons.CaretRight, Modifier.size(18.dp), tint = colors.onSurfaceVariant)
        }
    }
}
