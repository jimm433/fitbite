package app.fitbite.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.fitbite.core.designsystem.theme.LocalBrandPalette

/** 分組清單的外框：同一類的列放在同一塊，不要一列一張卡。 */
@Composable
fun GroupCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier.cardShadow().fillMaxWidth(),
        content = content,
    )
}

/** 列與列之間的細線，對齊文字開頭。 */
@Composable
fun RowDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, modifier = modifier.padding(start = 76.dp, end = 16.dp))
}

/** 圖示放在淡色圓角方塊裡。 */
@Composable
fun IconBadge(icon: Int, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(44.dp)
            .background(LocalBrandPalette.current.badge, MaterialTheme.shapes.small),
        contentAlignment = Alignment.Center,
    ) {
        FitIcon(icon, modifier = Modifier.size(24.dp), tint = LocalBrandPalette.current.onBadge)
    }
}

/** 全 App 共用的清單列：左圖示、中間標題與一行說明、右邊放數字或按鈕。 */
@Composable
fun IconRow(
    icon: Int,
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onClick: (() -> Unit)? = null,
    onClickLabel: String? = null,
    trailing: @Composable () -> Unit = {},
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClickLabel = onClickLabel, onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        IconBadge(icon)
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            if (!subtitle.isNullOrEmpty()) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = if (isLargeText()) 3 else 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        trailing()
    }
}

/** 會打開下一頁的列。 */
@Composable
fun LinkRow(icon: Int, title: String, subtitle: String, onClick: () -> Unit) {
    IconRow(icon, title, subtitle = subtitle, onClick = onClick) {
        FitIcon(FitIcons.CaretRight, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** 圓形的「＋」。看起來 40dp，可點範圍 48dp；[filled] 用在還沒做的事，已經有內容的用淡色。 */
@Composable
fun AddButton(description: String, onClick: () -> Unit, modifier: Modifier = Modifier, filled: Boolean = true) {
    val colors = MaterialTheme.colorScheme
    IconButton(onClick = onClick, modifier = modifier.size(48.dp)) {
        Box(
            modifier = Modifier.size(40.dp).clip(CircleShape).background(if (filled) colors.primary else colors.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            FitIcon(FitIcons.Plus, Modifier.size(20.dp), description, if (filled) colors.onPrimary else colors.onPrimaryContainer)
        }
    }
}

/** 子頁最上面的返回鍵與標題。 */
@Composable
fun BackHeader(title: String, onBack: () -> Unit, modifier: Modifier = Modifier, trailing: @Composable () -> Unit = {}) {
    Row(
        modifier = modifier.fillMaxWidth().padding(start = 8.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) { FitIcon(FitIcons.ArrowLeft, description = "返回") }
        Text(title, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f).padding(start = 4.dp))
        trailing()
    }
}
