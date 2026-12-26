package app.fitbite.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import app.fitbite.core.designsystem.theme.HomeLayout
import app.fitbite.core.designsystem.theme.LocalBrandPalette

/** 格子之間的間距，也是便當盒外框的粗細。 */
val BentoGap = 8.dp

private val BoxShape = RoundedCornerShape(34.dp)
private val CellShape = RoundedCornerShape(26.dp)

/** 便當盒：灰色外框裡放幾個 [BentoCell]，每格只講一件事。不是便當盒版面的主題沒有外框。 */
@Composable
fun BentoBox(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val palette = LocalBrandPalette.current
    val frame = if (palette.layout == HomeLayout.BENTO) Modifier.background(palette.rim, BoxShape).padding(BentoGap) else Modifier
    Column(
        modifier = modifier.fillMaxWidth().then(frame),
        verticalArrangement = Arrangement.spacedBy(BentoGap),
        content = content,
    )
}

/** 便當盒裡的一格。 */
@Composable
fun BentoCell(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.surface,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    if (onClick != null) {
        Surface(onClick = onClick, modifier = modifier, shape = CellShape, color = color, contentColor = contentColor, content = content)
    } else {
        Surface(modifier = modifier, shape = CellShape, color = color, contentColor = contentColor, content = content)
    }
}
