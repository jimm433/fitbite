package app.fitbite.feature.dashboard

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.fitbite.core.data.OutfitStore
import app.fitbite.core.designsystem.component.AddButton
import app.fitbite.core.designsystem.component.FitIcons
import app.fitbite.core.designsystem.component.IconRow
import app.fitbite.core.designsystem.component.PillButton
import app.fitbite.core.designsystem.component.RowDivider
import app.fitbite.core.designsystem.theme.LocalBrandPalette
import app.fitbite.core.domain.Hydration
import app.fitbite.core.domain.MealStamps
import app.fitbite.core.mascot.MascotAnimation
import app.fitbite.core.model.MealType
import app.fitbite.core.model.nameIn
import app.fitbite.feature.health.HealthState
import kotlin.math.abs
import kotlin.math.roundToInt

/** 「留白」和「卡卡湯屋」共用的清單：三餐、喝水、走路。 */
@Composable
internal fun TodayList(
    state: DashboardUiState,
    healthState: HealthState?,
    onOpenDiary: () -> Unit,
    onAddMeal: (MealType) -> Unit,
    onAddWater: (Int) -> Unit,
    onOpenHealth: () -> Unit,
) {
    // 三餐固定顯示，點心和宵夜有記才出現。
    val meals = MealType.entries.filter { it in MealStamps.MAIN || it in state.mealsLogged }
    // 列本身已有 16dp 內距，再加 4dp 就和頁面其他內容對齊。
    Column(modifier = Modifier.padding(horizontal = 4.dp)) {
        meals.forEach { meal ->
            val entries = state.entriesByMeal[meal].orEmpty()
            if (entries.isEmpty()) {
                IconRow(FitIcons.of(meal), meal.labelZh, subtitle = "還沒記", onClick = { onAddMeal(meal) }) {
                    AddButton("記錄${meal.labelZh}", onClick = { onAddMeal(meal) })
                }
            } else {
                IconRow(
                    icon = FitIcons.of(meal),
                    title = meal.labelZh,
                    subtitle = entries.joinToString("、") { it.name },
                    onClick = onOpenDiary,
                    onClickLabel = "看今天的日記",
                ) {
                    Text("%,d".format(entries.sumOf { it.kcal }.roundToInt()), style = MaterialTheme.typography.titleLarge)
                }
            }
            RowDivider()
        }
        IconRow(
            icon = FitIcons.DropFill,
            title = "喝水 %,d ml".format(state.waterMl),
            subtitle = "目標 %,d".format(state.waterGoalMl) + if (state.waterStreak >= 2) "，連 ${state.waterStreak} 天" else "",
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { onAddWater(-Hydration.CUP_ML) }, enabled = state.waterMl > 0) {
                    Text("−", style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { contentDescription = "少一杯" })
                }
                PillButton("＋1 杯", { onAddWater(Hydration.CUP_ML) })
            }
        }
        if (healthState is HealthState.Connected) {
            RowDivider()
            IconRow(
                icon = FitIcons.SneakerMove,
                title = "%,d 步".format(healthState.today.steps),
                subtitle = "消耗 ${healthState.today.activeKcal} 大卡",
                onClick = onOpenHealth,
                onClickLabel = "看健康資料",
            )
        }
    }
}

@Composable
internal fun MacroRow(state: DashboardUiState) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        MacroStat("蛋白質", state.consumedProteinG, state.target.proteinG, Modifier.weight(1f), state.partial.protein)
        MacroStat("碳水", state.consumedCarbG, state.target.carbG, Modifier.weight(1f), state.partial.carb)
        MacroStat("脂肪", state.consumedFatG, state.target.fatG, Modifier.weight(1f), state.partial.fat)
    }
}

/** 剩餘熱量的大字，三行：說明、數字、目標。 */
@Composable
private fun BigNumber(state: DashboardUiState, size: Int, modifier: Modifier = Modifier) {
    val remaining = state.target.kcal - state.consumedKcal
    Column(modifier = modifier) {
        Text(if (remaining >= 0) "還可以吃" else "已超過", style = MaterialTheme.typography.bodyLarge)
        Text(
            "%,d".format(abs(remaining)),
            style = MaterialTheme.typography.displayLarge.copy(fontSize = size.sp, lineHeight = (size * 1.08f).sp, letterSpacing = (-2).sp),
            maxLines = 1,
            overflow = TextOverflow.Visible,
            softWrap = false,
        )
        Text("大卡，目標 %,d".format(state.target.kcal), style = MaterialTheme.typography.bodyMedium)
    }
}

/** 首頁的毛絨夥伴，點了進夥伴頁。 */
@Composable
private fun HomePet(state: DashboardUiState, onOpen: () -> Unit, modifier: Modifier) {
    val context = LocalContext.current
    val outfit by remember { OutfitStore.getInstance(context) }.outfit.collectAsStateWithLifecycle()
    MascotAnimation(
        mascot = state.mascot,
        action = state.mood.action,
        outfit = outfit,
        modifier = modifier
            .clip(MaterialTheme.shapes.extraLarge)
            .clickable(onClickLabel = "看${state.mascot.nameIn(outfit.coats)}", onClick = onOpen),
    )
}

/** 「留白」的首頁上半：日期、大字、夥伴、一條進度。 */
@Composable
internal fun PlainHero(state: DashboardUiState, onOpenPet: () -> Unit, mail: @Composable (Modifier) -> Unit) = Box {
    val colors = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            listOfNotNull(todayLabel(), state.yesterdayLine).joinToString("\n"),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant,
        )
        Row(verticalAlignment = Alignment.Bottom) {
            BigNumber(state, 72, Modifier.weight(1f))
            if (state.mascotVisible) HomePet(state, onOpenPet, Modifier.size(140.dp))
        }
        val over = state.consumedKcal > state.target.kcal
        Meter(
            fractionOf(state.consumedKcal, state.target.kcal),
            if (over) colors.error else LocalBrandPalette.current.highlight,
            14.dp,
        )
        MacroRow(state)
    }
    mail(Modifier.align(Alignment.TopEnd).offset(x = 10.dp, y = (-10).dp))
}

private const val SCENE_WIDTH = 390f

private class SceneColors(val sky: List<Color>, val far: Color, val near: Color, val water: List<Color>, val front: Color, val ripple: Color)

private val DayScene = SceneColors(
    sky = listOf(Color(0xFF8FD0E6), Color(0xFFE3F5EE)),
    far = Color(0xFFB5DCC4),
    near = Color(0xFF7FBF9B),
    water = listOf(Color(0xFF8FD8D4), Color(0xFF3FA7A8)),
    front = Color(0xFF58B7B6),
    ripple = Color(0xFFD8F5F1),
)

private val NightScene = SceneColors(
    sky = listOf(Color(0xFF14303D), Color(0xFF2A5A62)),
    far = Color(0xFF2C5A55),
    near = Color(0xFF234A45),
    water = listOf(Color(0xFF2F7274), Color(0xFF1F5557)),
    front = Color(0xFF276466),
    ripple = Color(0xFF7FC4C1),
)

@Composable
private fun sceneColors(): SceneColors =
    if (LocalBrandPalette.current.background.luminance() > 0.5f) DayScene else NightScene

/** 讓天空延伸到狀態列後面。 */
internal fun Modifier.skyBehindStatusBar(): Modifier = composed {
    val sky = sceneColors().sky.first()
    drawBehind {
        val up = 120.dp.toPx()
        drawRect(sky, topLeft = Offset(0f, -up), size = Size(size.width, up + 1f))
    }
}

/** 「卡卡湯屋」：夥伴泡在溫泉裡，背景是山和天空。 */
@Composable
internal fun OnsenScene(state: DashboardUiState, onOpenPet: () -> Unit, mail: @Composable (Modifier) -> Unit) {
    val scene = sceneColors()
    val sheet = MaterialTheme.colorScheme.background
    val hillFar = remember { path("M0 175C60 110 120 120 170 165C230 90 310 80 390 150V330H0Z") }
    val hillNear = remember { path("M0 222C70 175 150 200 210 222C280 172 340 178 390 198V330H0Z") }
    val water = remember { path("M0 250C90 238 300 238 390 250V340H0Z") }
    val front = remember { path("M0 252C60 244 180 260 250 250S350 246 390 252V340H0Z") }
    val ripples = remember { path("M196 262q62 14 124 0M30 278q30 8 62 0M300 284q24 6 48 0") }
    Box(modifier = Modifier.fillMaxWidth().height(316.dp).clipToBounds()) {
        Canvas(Modifier.fillMaxSize()) {
            drawRect(Brush.verticalGradient(scene.sky, endY = size.height * 0.8f))
            stretched(hillFar, scene.far)
            stretched(hillNear, scene.near)
            stretched(water, Brush.verticalGradient(scene.water, startY = 238f, endY = 330f))
        }
        Column(modifier = Modifier.padding(start = 20.dp, top = 12.dp)) {
            Text(
                listOfNotNull(todayLabel(), state.yesterdayLine).joinToString("\n"),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(bottom = 14.dp),
            )
            BigNumber(state, 66)
        }
        if (state.mascotVisible) {
            HomePet(state, onOpenPet, Modifier.align(Alignment.TopEnd).offset(x = (-4).dp, y = 82.dp).size(204.dp))
        }
        Canvas(Modifier.fillMaxSize()) {
            stretched(front, scene.front)
            scaleX { drawPath(ripples, scene.ripple, style = Stroke(3f, cap = StrokeCap.Round)) }
            // 下面的內容像一張紙，蓋住池水。
            val r = 28.dp.toPx()
            drawRoundRect(sheet, topLeft = Offset(0f, size.height - r), size = Size(size.width, r * 2), cornerRadius = CornerRadius(r))
        }
        mail(Modifier.align(Alignment.TopEnd).padding(top = 4.dp, end = 10.dp))
    }
}

private fun path(data: String): Path = PathParser().parsePathString(data).toPath()

/** 路徑以 390 寬、dp 高來畫，寬度跟著螢幕拉伸。 */
private fun DrawScope.scaleX(draw: DrawScope.() -> Unit) {
    drawContext.canvas.save()
    drawContext.canvas.scale(size.width / SCENE_WIDTH, density)
    draw()
    drawContext.canvas.restore()
}

private fun DrawScope.stretched(path: Path, color: Color) = scaleX { drawPath(path, color) }

private fun DrawScope.stretched(path: Path, brush: Brush) = scaleX { drawPath(path, brush) }
