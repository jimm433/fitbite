package app.fitbite.feature.profile

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.fitbite.core.designsystem.component.FitIcon
import app.fitbite.core.designsystem.component.FitIcons
import app.fitbite.core.designsystem.component.isLargeText
import app.fitbite.core.designsystem.theme.LocalBrandPalette
import app.fitbite.core.domain.Fasting
import kotlin.math.cos
import kotlin.math.sin

/** 一天的時鐘：中午在最上面、半夜在最下面，順時針走。 */
private fun angleOf(minute: Int): Float = (minute - 720).mod(Fasting.DAY) * 360f / Fasting.DAY - 90f

private const val STROKE = 26f

/**
 * 24 小時的圓環。粗的一段是可以吃的時間，小點是建議用餐的時間，月亮是睡覺，[nowMinute] 的圓鈕是現在。
 * 放在品牌色的卡片上（OnHero）。中間三行字，字體放大時移到圓環下面才不會擠。
 */
@Composable
internal fun FastingDial(
    plan: Fasting.Plan?,
    meals: List<Fasting.Meal>,
    answers: Fasting.Answers,
    small: String,
    big: String,
    below: String,
    modifier: Modifier = Modifier,
    nowMinute: Int? = null,
    /** 這次先不斷食：時間還在，但畫淡一點。 */
    faded: Boolean = false,
) {
    val brand = LocalBrandPalette.current
    val large = isLargeText()
    val words: @Composable () -> Unit = {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(small, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
            Text(big, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold), textAlign = TextAlign.Center)
            Text(below, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
        }
    }
    val spoken = buildString {
        if (plan != null) append("${Fasting.clock(plan.open)} 到 ${Fasting.clock(plan.close)} 吃東西。")
        append(meals.joinToString("，") { "${it.type.labelZh} ${Fasting.clock(it.minute)}" })
    }
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(modifier = Modifier.widthIn(max = 272.dp).fillMaxWidth().aspectRatio(1f), contentAlignment = Alignment.Center) {
            val ring = if (faded) brand.heroRing.copy(alpha = 0.35f) else brand.heroRing
            val ink = LocalContentColor.current
            Canvas(Modifier.fillMaxSize().clearAndSetSemantics { contentDescription = spoken }) {
                val w = STROKE.dp.toPx()
                // 圓鈕比圓環粗一點，邊緣要留給它。
                val inset = w / 2 + 4.dp.toPx()
                val box = Size(size.width - inset * 2, size.height - inset * 2)
                val corner = Offset(inset, inset)
                val radius = box.width / 2
                fun at(minute: Int, r: Float = radius): Offset {
                    val a = Math.toRadians(angleOf(minute).toDouble())
                    return Offset(center.x + r * cos(a).toFloat(), center.y + r * sin(a).toFloat())
                }
                drawArc(brand.heroRingTrack, 0f, 360f, false, corner, box, style = Stroke(w))
                if (plan != null) {
                    // 圓頭會多出半個線寬，扣掉才會剛好停在時間上。
                    val cap = Math.toDegrees((w / 2 / radius).toDouble()).toFloat()
                    val sweep = plan.eatMinutes * 360f / Fasting.DAY
                    drawArc(ring, angleOf(plan.open) + cap, sweep - cap * 2, false, corner, box, style = Stroke(w, cap = StrokeCap.Round))
                }
                meals.forEach { drawCircle(if (plan != null) brand.heroEnd else brand.heroRing, 5.dp.toPx(), at(it.minute + if (plan != null && it.minute == plan.open) 24 else 0)) }
                // 每 6 小時一個長刻度，其他每 2 小時短短一點。
                for (hour in 0 until 24 step 2) {
                    val major = hour % 6 == 0
                    val from = radius - w / 2 - 6.dp.toPx()
                    drawLine(ink.copy(alpha = if (major) 0.7f else 0.3f), at(hour * 60, from), at(hour * 60, from - (if (major) 6 else 3).dp.toPx()), 1.5.dp.toPx(), StrokeCap.Round)
                }
                if (nowMinute != null) {
                    drawCircle(brand.onHero, w / 2 + 4.dp.toPx(), at(nowMinute))
                    drawCircle(brand.surface, w / 2, at(nowMinute))
                }
            }
            listOf(0f to -1f, 1f to 0f, 0f to 1f, -1f to 0f).zip(listOf("12", "18", "0", "6")).forEach { (side, label) ->
                Text(
                    label,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.align(BiasAlignment(side.first * 0.70f, side.second * 0.70f)).clearAndSetSemantics {},
                )
            }
            // 睡覺時間的中間；和「現在」重疊時先讓給現在。
            val asleep = answers.wake - (answers.wake - answers.sleep).mod(Fasting.DAY) / 2
            val near = nowMinute != null && (nowMinute - asleep + 720).mod(Fasting.DAY) - 720 in -75..75
            if (!near) {
                val a = Math.toRadians(angleOf(asleep).toDouble())
                FitIcon(
                    FitIcons.Moon,
                    Modifier.align(BiasAlignment(cos(a).toFloat() * 0.93f, sin(a).toFloat() * 0.93f)).size(18.dp),
                )
            }
            if (!large) Box(Modifier.padding(64.dp)) { words() }
        }
        if (large) words()
    }
}
