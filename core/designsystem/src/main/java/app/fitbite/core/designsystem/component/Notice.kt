package app.fitbite.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.fitbite.core.designsystem.theme.LocalBrandPalette

/** 全 App 共用的小提示位置：畫面下方置中，在懸浮導覽列上面。放在頁面最外層的 Box 裡。 */
@Composable
fun BoxScope.NoticeHost(state: SnackbarHostState) {
    SnackbarHost(
        state,
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .padding(bottom = LocalBarInset.current)
            .padding(horizontal = 20.dp, vertical = 12.dp),
    ) { data -> Notice(data.visuals.message, data.visuals.actionLabel, data::performAction) }
}

/** 小提示：跟著主題的卡片，寬度依文字長短，不佔滿整排。 */
@Composable
fun Notice(message: String, actionLabel: String? = null, onAction: () -> Unit = {}) {
    val brand = LocalBrandPalette.current
    val shape = RoundedCornerShape(26.dp)
    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shadowElevation = 8.dp,
        modifier = Modifier.widthIn(max = 480.dp).border(1.dp, brand.rim, shape),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.heightIn(min = 52.dp).padding(start = 18.dp, end = if (actionLabel == null) 20.dp else 6.dp),
        ) {
            Box(Modifier.size(8.dp).background(brand.highlight, CircleShape))
            Text(
                message,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f, fill = false).padding(start = 12.dp, top = 12.dp, bottom = 12.dp),
            )
            if (actionLabel != null) TextButton(onClick = onAction) { Text(actionLabel) }
        }
    }
}
