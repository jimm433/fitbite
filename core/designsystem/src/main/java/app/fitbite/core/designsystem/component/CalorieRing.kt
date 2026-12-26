package app.fitbite.core.designsystem.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.fitbite.core.designsystem.theme.FitBiteTheme

/**
 * 每日熱量圓環：中間顯示剩餘熱量，外圈為已攝取比例。
 */
@Composable
fun CalorieRing(
    consumedKcal: Int,
    targetKcal: Int,
    modifier: Modifier = Modifier,
    size: Dp = 208.dp,
    strokeWidth: Dp = 14.dp,
) {
    val progress = if (targetKcal <= 0) 0f else (consumedKcal.toFloat() / targetKcal).coerceIn(0f, 1f)
    val animated by animateFloatAsState(targetValue = progress, animationSpec = tween(600), label = "calorieRing")
    val remaining = targetKcal - consumedKcal
    val brand = app.fitbite.core.designsystem.theme.LocalBrandPalette.current
    val track = brand.heroRingTrack
    val bar = if (remaining >= 0) brand.heroRing else MaterialTheme.colorScheme.error

    Box(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = "今日剩餘 $remaining 大卡，目標 $targetKcal 大卡" },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val stroke = Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Round)
            val inset = strokeWidth.toPx() / 2
            val arcSize = androidx.compose.ui.geometry.Size(this.size.width - inset * 2, this.size.height - inset * 2)
            val topLeft = androidx.compose.ui.geometry.Offset(inset, inset)
            drawArc(color = track, startAngle = -90f, sweepAngle = 360f, useCenter = false, topLeft = topLeft, size = arcSize, style = stroke)
            drawArc(color = bar, startAngle = -90f, sweepAngle = 360f * animated, useCenter = false, topLeft = topLeft, size = arcSize, style = stroke)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = if (remaining >= 0) "還可以吃" else "已超過",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(text = "%,d".format(kotlin.math.abs(remaining)), style = if (size < 180.dp) MaterialTheme.typography.displayMedium else MaterialTheme.typography.displayLarge)
            Text(
                text = "大卡",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun CalorieRingPreview() {
    FitBiteTheme { CalorieRing(consumedKcal = 860, targetKcal = 1_600) }
}
