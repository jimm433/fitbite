package app.fitbite.feature.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.fitbite.core.data.OutfitStore
import app.fitbite.core.designsystem.component.BentoCell
import app.fitbite.core.designsystem.component.FitIcon
import app.fitbite.core.designsystem.component.FitIcons
import app.fitbite.core.designsystem.theme.LocalBrandPalette
import app.fitbite.core.domain.MealStamps
import app.fitbite.core.domain.PetCare
import app.fitbite.core.mascot.MascotAnimation
import app.fitbite.core.model.MascotAction
import app.fitbite.core.model.nameIn
import kotlinx.coroutines.delay

// 機身與液晶螢幕是一台實體小機器，深色模式也維持同樣的顏色。
private val Lcd = Color(0xFFDFE8CF)
private val LcdGrid = Color(0xFFCFDABD)
private val LcdInk = Color(0xFF17181A)
private val ScreenShape = RoundedCornerShape(18.dp)

/** 按鈕按下後，夥伴暫時做的動作和說的話。 */
private data class Reaction(val action: MascotAction, val line: String, val count: Int)

/**
 * 首頁的電子寵物機：液晶螢幕裡是像素夥伴，上面三個狀態跟著今天的記錄走，
 * 下面三顆按鈕就是最常做的事。點螢幕進夥伴頁。
 */
@Composable
internal fun PetDevice(
    state: DashboardUiState,
    needs: List<PetCare.Need>,
    onOpen: () -> Unit,
    onFeed: () -> Unit,
    onDrink: () -> Unit,
    onPet: () -> Unit,
    modifier: Modifier = Modifier,
    pixelated: Boolean = true,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val outfit by remember { OutfitStore.getInstance(context) }.outfit.collectAsStateWithLifecycle()
    var reaction by remember(state.mascot) { mutableStateOf<Reaction?>(null) }
    LaunchedEffect(reaction) {
        if (reaction != null) {
            delay(3_500)
            reaction = null
        }
    }
    fun react(action: MascotAction, line: String) {
        haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
        reaction = Reaction(action, line, (reaction?.count ?: 0) + 1)
    }

    val name = state.mascot.nameIn(outfit.coats)
    val sleeping = state.mood.action == MascotAction.SLEEP
    val bubble = RoundedCornerShape(if (pixelated) 0.dp else 8.dp)
    val line = reaction?.line ?: PetCare.shortLine(needs, sleeping)

    BentoCell(modifier = modifier, color = LocalBrandPalette.current.highlight, contentColor = LcdInk) {
        Column(modifier = Modifier.padding(start = 10.dp, end = 10.dp, top = 10.dp, bottom = 8.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(178.dp)
                    .clip(ScreenShape)
                    .drawBehind { if (pixelated) drawLcd() else drawMeadow() }
                    .border(3.dp, LcdInk, ScreenShape)
                    .clickable(onClickLabel = "看$name", onClick = onOpen),
            ) {
                MascotAnimation(
                    mascot = state.mascot,
                    action = reaction?.action ?: state.mood.action,
                    outfit = outfit,
                    pixelated = pixelated,
                    modifier = Modifier.align(Alignment.BottomCenter).offset(x = 14.dp, y = if (pixelated) (-3).dp else 0.dp).size(140.dp),
                )
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 11.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    val main = MealStamps.MAIN.count { it in state.mealsLogged }
                    Status(FitIcons.BowlFoodFill, "三餐記了 $main 餐", main, 3)
                    val water = (state.waterMl * 4 / state.waterGoalMl.coerceAtLeast(1)).coerceIn(0, 4)
                    Status(FitIcons.DropFill, "喝水進度 $water／4", water, 4)
                    val hearts = PetCare.hearts(state.petDays)
                    Status(FitIcons.HeartFill, "親密度 $hearts／4", hearts, 4)
                }
                Text(
                    text = line,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier
                        .padding(start = 11.dp, top = 32.dp)
                        .background(Color.White, bubble)
                        .border(2.dp, LcdInk, bubble)
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
            Row(modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                DeviceKey(FitIcons.ForkKnifeFill, "餵飯", "記一餐", Modifier.weight(1f), onFeed)
                DeviceKey(FitIcons.DropFill, "喝水", "多喝一杯水", Modifier.weight(1f)) {
                    react(MascotAction.WATER, "咕嚕咕嚕")
                    onDrink()
                }
                DeviceKey(FitIcons.HandPalmFill, "摸摸", "摸摸$name", Modifier.weight(1f)) {
                    react(MascotAction.CHEER, "好開心")
                    onPet()
                }
            }
        }
    }
}

/** 液晶格線，加上夥伴腳下的一排地板。 */
private fun DrawScope.drawLcd() {
    drawRect(Lcd)
    val step = 4.dp.toPx()
    val line = 1.dp.toPx()
    var x = step
    while (x < size.width) {
        drawRect(LcdGrid, Offset(x, 0f), Size(line, size.height))
        x += step
    }
    var y = step
    while (y < size.height) {
        drawRect(LcdGrid, Offset(0f, y), Size(size.width, line))
        y += step
    }
    val dash = 8.dp.toPx()
    val floorY = size.height - 16.dp.toPx()
    x = 0f
    while (x < size.width) {
        drawRect(LcdInk, Offset(x, floorY), Size(dash, 2.dp.toPx()))
        x += dash * 1.5f
    }
}

/** 毛絨夥伴的背景：天空和草地。 */
private fun DrawScope.drawMeadow() {
    val ground = size.height - 32.dp.toPx()
    drawRect(Brush.verticalGradient(listOf(Color(0xFFCFE9F5), Color(0xFFF4FBFD)), endY = ground))
    drawRect(Color(0xFFA8D5A2), Offset(0f, ground), Size(size.width, size.height - ground))
    drawRect(LcdInk, Offset(0f, ground), Size(size.width, 3.dp.toPx()))
}

@Composable
private fun Status(icon: Int, description: String, filled: Int, total: Int) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        modifier = Modifier.clearAndSetSemantics { contentDescription = description },
    ) {
        FitIcon(icon, Modifier.size(14.dp), tint = LcdInk)
        repeat(total) { i ->
            Box(
                Modifier
                    .size(width = 6.dp, height = 9.dp)
                    .then(if (i < filled) Modifier.background(LcdInk) else Modifier.border(1.5.dp, LcdInk)),
            )
        }
    }
}

/** 機身上的圓按鈕，按下去會往下沉一點。 */
@Composable
private fun DeviceKey(icon: Int, label: String, description: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(MaterialTheme.shapes.small)
            .clickable(source, indication = null, onClickLabel = description, role = Role.Button, onClick = onClick),
    ) {
        Box(modifier = Modifier.width(42.dp).height(45.dp)) {
            Box(Modifier.offset(y = 3.dp).size(42.dp).background(Color(0x40000000), CircleShape))
            Box(
                modifier = Modifier.offset(y = if (pressed) 3.dp else 0.dp).size(42.dp).background(LcdInk, CircleShape),
                contentAlignment = Alignment.Center,
            ) { FitIcon(icon, Modifier.size(20.dp), tint = LocalBrandPalette.current.highlight) }
        }
        Text(label, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(top = 3.dp))
    }
}
