package app.fitbite.core.designsystem.component

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.layout.Layout
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** 膠囊按鈕：[filled] 為主要動作（珊瑚實心），否則淺色底。 */
@Composable
fun PillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    filled: Boolean = false,
    enabled: Boolean = true,
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        color = if (filled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer,
        contentColor = if (filled) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onPrimaryContainer,
        modifier = modifier.alpha(if (enabled) 1f else 0.5f),
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelLarge,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
        )
    }
}

/**
 * 一樣寬的膠囊按鈕，排成對齊的格子。一排放幾個由最長的字決定（最多 [maxColumns]），
 * 能整除就選整除的，最後一排才不會只剩一個。
 */
@Composable
fun PillGrid(labels: List<String>, onClick: (Int) -> Unit, modifier: Modifier = Modifier, maxColumns: Int = 5) {
    EvenGrid(maxColumns, modifier) {
        labels.forEachIndexed { i, label ->
            Surface(
                onClick = { onClick(i) },
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ) {
                Box(Modifier.heightIn(min = 44.dp).padding(horizontal = 6.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
                    Text(label, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
                }
            }
        }
    }
}

/** 每格一樣大，欄數由最寬的內容決定。 */
@Composable
fun EvenGrid(maxColumns: Int, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Layout(content, modifier) { measurables, constraints ->
        if (measurables.isEmpty()) return@Layout layout(constraints.minWidth, 0) {}
        val gap = 8.dp.roundToPx()
        val widest = measurables.maxOf { it.maxIntrinsicWidth(Constraints.Infinity) }
        val fit = ((constraints.maxWidth + gap) / (widest + gap)).coerceIn(1, minOf(maxColumns, measurables.size))
        val even = (fit downTo 1).first { measurables.size % it == 0 }
        val columns = if (even * 4 >= fit * 3) even else fit
        val cell = (constraints.maxWidth - gap * (columns - 1)) / columns
        val height = measurables.maxOf { it.minIntrinsicHeight(cell) }
        val placeables = measurables.map { it.measure(Constraints.fixed(cell, height)) }
        val rows = (placeables.size + columns - 1) / columns
        layout(constraints.maxWidth, rows * height + (rows - 1) * gap) {
            placeables.forEachIndexed { i, p -> p.placeRelative((i % columns) * (cell + gap), (i / columns) * (height + gap)) }
        }
    }
}

/** 圓角方塊裡放一個 emoji，當作區塊圖示。 */
@Composable
fun EmojiBadge(emoji: String, modifier: Modifier = Modifier, size: Dp = 40.dp) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = modifier.size(size),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(emoji, fontSize = (size.value * 0.48f).sp)
        }
    }
}

/** 可以選的標籤，排成對齊的格子；單選時 [selected] 只放一個。 */
@Composable
fun <T> ChipGroup(
    options: List<Pair<T, String>>,
    selected: Set<T>,
    onToggle: (T) -> Unit,
    modifier: Modifier = Modifier,
    maxColumns: Int = 4,
    enabled: (T) -> Boolean = { true },
) {
    val colors = MaterialTheme.colorScheme
    EvenGrid(maxColumns, modifier) {
        options.forEach { (value, label) ->
            val on = value in selected
            Surface(
                selected = on,
                onClick = { onToggle(value) },
                enabled = enabled(value),
                shape = RoundedCornerShape(14.dp),
                color = if (on) colors.primary else colors.surface,
                contentColor = if (on) colors.onPrimary else colors.onSurface,
                border = if (on) null else BorderStroke(1.dp, colors.outlineVariant),
                modifier = Modifier.alpha(if (enabled(value)) 1f else 0.5f),
            ) {
                Box(Modifier.heightIn(min = 44.dp).padding(horizontal = 8.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
                    Text(label, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
                }
            }
        }
    }
}
