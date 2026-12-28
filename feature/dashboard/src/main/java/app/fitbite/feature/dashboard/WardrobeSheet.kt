package app.fitbite.feature.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.fitbite.core.designsystem.component.EvenGrid
import app.fitbite.core.designsystem.component.SegmentedSelector
import app.fitbite.core.mascot.MascotAnimation
import app.fitbite.core.mascot.outfitThumbnail
import app.fitbite.core.model.Mascot
import app.fitbite.core.model.MascotAction
import app.fitbite.core.model.Outfit
import app.fitbite.core.model.nameIn

private enum class Rack(val labelZh: String) { HAT("帽子"), SCARF("領巾"), PROP("道具") }

/** 夥伴的衣櫃：帽子、領巾顏色與道具，點了立刻換上。 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun WardrobeSheet(
    mascot: Mascot,
    outfit: Outfit,
    level: Int,
    hats: Set<Outfit.Hat>,
    onWear: (Outfit) -> Unit,
    onDismiss: () -> Unit,
    pixelPet: Boolean = false,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Wardrobe(mascot, outfit, level, hats, onWear, Modifier.navigationBarsPadding(), pixelPet)
    }
}

/** [hats] 是打贏大魔王拿到的帽子，還沒拿到的不顯示。[pixelPet] 時旁邊多放一隻像素版，因為首頁看到的是那一隻。 */
@Composable
fun Wardrobe(
    mascot: Mascot,
    outfit: Outfit,
    level: Int,
    hats: Set<Outfit.Hat>,
    onWear: (Outfit) -> Unit,
    modifier: Modifier = Modifier,
    pixelPet: Boolean = false,
) {
    var rack by rememberSaveable { mutableStateOf(Rack.HAT) }
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("${mascot.nameIn(outfit.coats)}的衣櫃", style = MaterialTheme.typography.headlineMedium)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.Bottom,
        ) {
            MascotAnimation(mascot, MascotAction.WAVE, Modifier.size(190.dp), outfit = outfit)
            if (pixelPet) {
                MascotAnimation(
                    mascot = mascot,
                    action = MascotAction.WAVE,
                    modifier = Modifier.size(120.dp),
                    contentDescription = "首頁的像素${mascot.nameIn(outfit.coats)}",
                    outfit = outfit,
                    pixelated = true,
                )
            }
        }
        SegmentedSelector(options = Rack.entries.map { it to it.labelZh }, selected = rack, onSelect = { rack = it })
        EvenGrid(maxColumns = 3) {
            when (rack) {
                Rack.HAT -> Outfit.Hat.entries.filter { !it.prize || it in hats }.forEach { hat ->
                    Tile(hat.labelZh, hat.level, level, hat == outfit.hat, { onWear(outfit.copy(hat = hat)) }) {
                        // 帽子圖的上方留了給帽尖的空白，往上移一點才置中。
                        Thumbnail(outfitThumbnail(hat), Modifier.offset(y = (-8).dp))
                    }
                }
                Rack.SCARF -> Outfit.Scarf.entries.forEach { scarf ->
                    Tile(scarf.labelZh, scarf.level, level, scarf == outfit.scarf, { onWear(outfit.copy(scarf = scarf)) }) { Bandana(scarf) }
                }
                Rack.PROP -> Outfit.Prop.entries.forEach { prop ->
                    Tile(prop.labelZh, prop.level, level, prop == outfit.prop, { onWear(outfit.copy(prop = prop)) }) { Thumbnail(outfitThumbnail(prop)) }
                }
            }
        }
        Text(
            "現在是等級 $level。有記錄的日子越多，等級越高，跟吃多吃少沒有關係。",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** 一件裝扮：上面是圖，下面是名字；等級還沒到時寫要幾級。 */
@Composable
private fun Tile(label: String, needs: Int, level: Int, selected: Boolean, onClick: () -> Unit, picture: @Composable () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val open = level >= needs
    Surface(
        selected = selected,
        onClick = onClick,
        enabled = open,
        shape = MaterialTheme.shapes.medium,
        color = if (selected) colors.primaryContainer else colors.surfaceContainer,
        contentColor = if (selected) colors.onPrimaryContainer else colors.onSurface,
        border = if (selected) BorderStroke(2.dp, colors.primary) else null,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
        ) {
            Box(Modifier.size(64.dp).alpha(if (open) 1f else 0.35f), contentAlignment = Alignment.Center) { picture() }
            Text(
                text = if (open) label else "等級 $needs",
                style = MaterialTheme.typography.labelLarge,
                textAlign = TextAlign.Center,
                color = if (open) Color.Unspecified else colors.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun Thumbnail(res: Int?, modifier: Modifier = Modifier) {
    if (res != null) {
        Image(painterResource(res), contentDescription = null, modifier = modifier.size(64.dp))
    } else {
        val color = MaterialTheme.colorScheme.outline
        Canvas(Modifier.size(28.dp)) {
            val line = 2.dp.toPx()
            drawCircle(color, radius = size.minDimension / 2 - line, style = Stroke(line))
            drawLine(color, center.copy(x = size.width * 0.24f, y = size.height * 0.76f), center.copy(x = size.width * 0.76f, y = size.height * 0.24f), line)
        }
    }
}

/** 三角領巾，顏色和夥伴戴起來的一樣。 */
@Composable
private fun Bandana(scarf: Outfit.Scarf) {
    fun shade(value: Float) = Color.hsv(scarf.hue, scarf.saturation, (value * scarf.brightness).coerceAtMost(1f))
    Canvas(Modifier.size(52.dp)) {
        val w = size.width
        val h = size.height
        val round = Stroke(w * 0.1f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val cloth = Path().apply {
            moveTo(w * 0.1f, h * 0.3f)
            quadraticTo(w * 0.42f, h * 0.44f, w * 0.76f, h * 0.3f)
            lineTo(w * 0.44f, h * 0.82f)
            close()
        }
        val ends = Path().apply {
            moveTo(w * 0.8f, h * 0.3f)
            lineTo(w * 0.94f, h * 0.16f)
            moveTo(w * 0.8f, h * 0.3f)
            lineTo(w * 0.94f, h * 0.46f)
        }
        drawPath(ends, shade(0.56f), style = Stroke(w * 0.13f, cap = StrokeCap.Round))
        drawPath(cloth, shade(0.64f), style = Fill)
        drawPath(cloth, shade(0.64f), style = round)
        drawCircle(shade(0.6f), w * 0.085f, center.copy(x = w * 0.8f, y = h * 0.3f))
    }
}
