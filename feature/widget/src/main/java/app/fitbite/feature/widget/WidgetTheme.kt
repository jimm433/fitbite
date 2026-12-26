package app.fitbite.feature.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.glance.color.ColorProvider
import app.fitbite.core.data.AppearanceRepository
import app.fitbite.core.data.ThemeMode
import app.fitbite.core.designsystem.theme.BrandPalette
import app.fitbite.core.designsystem.theme.BrandStyle
import app.fitbite.core.designsystem.theme.palette
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import androidx.glance.unit.ColorProvider as GlanceColor

/** 小工具的用色：跟著 App 選的主題；外觀固定深色或淺色時也一起固定。 */
internal data class WidgetColors(val light: BrandPalette, val dark: BrandPalette) {
    fun pick(color: (BrandPalette) -> Color): GlanceColor = ColorProvider(day = color(light), night = color(dark))

    companion object {
        fun of(style: BrandStyle, mode: ThemeMode) = WidgetColors(
            light = style.palette(dark = mode == ThemeMode.DARK),
            dark = style.palette(dark = mode != ThemeMode.LIGHT),
        )

        suspend fun load(context: Context): WidgetColors {
            val appearance = AppearanceRepository.getInstance(context)
            return of(BrandStyle.of(appearance.brandStyle.first()), appearance.themeMode.first())
        }
    }
}

private val LocalWidgetColors = staticCompositionLocalOf { WidgetColors.of(BrandStyle.BENTO, ThemeMode.SYSTEM) }

internal val WidgetBg: GlanceColor @Composable get() = LocalWidgetColors.current.pick { it.surface }
internal val WidgetInk: GlanceColor @Composable get() = LocalWidgetColors.current.pick { it.ink }
internal val WidgetInkSoft: GlanceColor @Composable get() = LocalWidgetColors.current.pick { it.inkSoft }
internal val WidgetTrack: GlanceColor @Composable get() = LocalWidgetColors.current.pick { it.containerHigh }
internal val WidgetPrimary: GlanceColor @Composable get() = LocalWidgetColors.current.pick { it.primary }
internal val WidgetOnPrimary: GlanceColor @Composable get() = LocalWidgetColors.current.pick { it.onPrimary }
internal val WidgetPrimaryContainer: GlanceColor @Composable get() = LocalWidgetColors.current.pick { it.primaryContainer }
internal val WidgetOnPrimaryContainer: GlanceColor @Composable get() = LocalWidgetColors.current.pick { it.onPrimaryContainer }

private val reloads = MutableStateFlow(0)

/**
 * 資料或主題變了，畫小工具前先呼叫。
 * 小工具剛畫完的一小段時間內，系統只會重畫、不會重跑 provideGlance，要靠這個讓畫面重讀資料。
 */
internal fun markWidgetsStale() = reloads.update { it + 1 }

/** 提供最新的今日資料與主題用色；[initial] 是 provideGlance 先讀好的那份。 */
@Composable
internal fun WidgetTheme(context: Context, initial: WidgetData, content: @Composable (WidgetData) -> Unit) {
    val first = remember { reloads.value }
    val version by reloads.collectAsState()
    val data by produceState(initial, version) {
        if (version != first) value = loadWidgetData(context)
    }
    CompositionLocalProvider(LocalWidgetColors provides data.colors) { content(data) }
}
