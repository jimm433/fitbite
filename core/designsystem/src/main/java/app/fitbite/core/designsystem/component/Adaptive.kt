package app.fitbite.core.designsystem.component

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** 單欄內容最寬到這裡，再寬一行字會太長、不好讀。 */
val SingleColumnWidth = 640.dp

/** 兩欄內容最寬到這裡，平板上才不會散得太開。 */
val TwoColumnWidth = 1000.dp

/**
 * 視窗大小分類，依視窗而不是裝置判斷：折疊機開合、分割畫面、橫向都會跟著變。
 * [wide] 可以排兩欄（折疊機展開、橫向）；[short] 高度很矮（手機橫向），導覽列要讓到旁邊。
 */
data class WindowShape(val wide: Boolean = false, val short: Boolean = false)

val LocalWindowShape = compositionLocalOf { WindowShape() }

/** 懸浮導覽列蓋住的高度；可以捲動的分頁把它加在最底部，小提示也放在它上面。子頁沒有導覽列，是 0。 */
val LocalBarInset = compositionLocalOf<Dp> { 0.dp }

/** 依目前視窗大小提供 [LocalWindowShape]。 */
@Composable
fun ProvideWindowShape(content: @Composable () -> Unit) {
    val px = LocalWindowInfo.current.containerSize
    val shape = with(LocalDensity.current) { WindowShape(wide = px.width.toDp() >= 600.dp, short = px.height.toDp() < 480.dp) }
    CompositionLocalProvider(LocalWindowShape provides shape, content = content)
}

/** 系統字體放大到並排會擠在一起，改成上下排。 */
@Composable
@ReadOnlyComposable
fun isLargeText(): Boolean = LocalDensity.current.fontScale >= 1.25f

/** 填滿畫面；畫面比 [maxWidth] 寬時內容置中，不拉長。 */
fun Modifier.centered(maxWidth: Dp): Modifier =
    fillMaxSize().wrapContentWidth(Alignment.CenterHorizontally).widthIn(max = maxWidth).fillMaxWidth()
