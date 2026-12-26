package app.fitbite.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** 使用者可以選的主題。功能和收納都一樣，只有配色和首頁版面不同。 */
enum class BrandStyle(val label: String) {
    BENTO("黑白黃便當"),
    LUNCHBOX("彩色便當"),
    PLAIN("留白"),
    ONSEN("卡卡湯屋"),
    ;

    companion object {
        /** 從存起來的名稱找主題；沒選過或名稱已經不在就用預設的黑白黃便當。 */
        fun of(name: String?): BrandStyle = entries.firstOrNull { it.name == name } ?: BENTO
    }
}

/** 首頁的版面。 */
enum class HomeLayout {
    /** 深色外框裡一格一件事。 */
    BENTO,

    /** 白底大字，用細線分開。 */
    PLAIN,

    /** 夥伴泡在溫泉裡的風景，下面接清單。 */
    ONSEN,
}

/**
 * 一套風格的完整用色。[hero] 是首頁頂部和重點卡片的漸層，[onHero] 是上面的字色。
 */
@Immutable
data class BrandPalette(
    val background: Color,
    val surface: Color,
    val container: Color,
    val containerHigh: Color,
    val outline: Color,
    val ink: Color,
    val inkSoft: Color,
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    /** 「完成、達標」用的綠。 */
    val success: Color,
    val successContainer: Color,
    /** 點綴色（金、黃）。 */
    val highlight: Color,
    val heroStart: Color,
    val heroEnd: Color,
    val onHero: Color,
    /** 進度環在漸層上的顏色。 */
    val heroRing: Color,
    val heroRingTrack: Color,
    val error: Color,
    /** 便當盒外框與卡片描邊。 */
    val rim: Color = primary,
    /** 卡片描邊的粗細；0 是不描邊。 */
    val cardBorder: Dp = 0.dp,
    val layout: HomeLayout = HomeLayout.BENTO,
    /** 圖示後面的小方塊。 */
    val badge: Color = primaryContainer,
    val onBadge: Color = onPrimaryContainer,
    /** 便當盒裡的喝水與走路格、三餐格。 */
    val sideCell: Color = container,
    val onSideCell: Color = ink,
    val mealsCell: Color = surface,
    val onMealsCell: Color = ink,
)

internal object Palettes {
    val BentoLight = BrandPalette(
        background = Color(0xFFFFFFFF),
        surface = Color(0xFFFFFFFF),
        container = Color(0xFFF1F2F3),
        containerHigh = Color(0xFFE4E6E8),
        outline = Color(0xFFE4E6E8),
        ink = Color(0xFF17181A),
        inkSoft = Color(0xFF64676D),
        primary = Color(0xFF17181A),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFFFD83D),
        onPrimaryContainer = Color(0xFF17181A),
        success = Color(0xFF17181A),
        successContainer = Color(0xFFFFF3BF),
        highlight = Color(0xFFFFD83D),
        heroStart = Color(0xFFFFD83D),
        heroEnd = Color(0xFFFFD83D),
        onHero = Color(0xFF17181A),
        heroRing = Color(0xFF17181A),
        heroRingTrack = Color(0x2617181A),
        error = Color(0xFFC62828),
        rim = Color(0xFFD6D9DD),
        cardBorder = 2.dp,
    )
    val BentoDark = BrandPalette(
        background = Color(0xFF0F1011),
        surface = Color(0xFF1C1D20),
        container = Color(0xFF2A2C30),
        containerHigh = Color(0xFF3A3C42),
        outline = Color(0xFF34363B),
        ink = Color(0xFFF5F5F6),
        inkSoft = Color(0xFFAEB1B8),
        primary = Color(0xFFFFD83D),
        onPrimary = Color(0xFF17181A),
        primaryContainer = Color(0xFF453C12),
        onPrimaryContainer = Color(0xFFFFE98A),
        success = Color(0xFFFFD83D),
        successContainer = Color(0xFF3A3413),
        highlight = Color(0xFFFFD83D),
        heroStart = Color(0xFF3A3413),
        heroEnd = Color(0xFF3A3413),
        onHero = Color(0xFFFFF6D6),
        heroRing = Color(0xFFFFD83D),
        heroRingTrack = Color(0x33FFFFFF),
        error = Color(0xFFFFB4AB),
        rim = Color(0xFF3A3C42),
        cardBorder = 2.dp,
    )
    val PlainLight = BrandPalette(
        background = Color(0xFFFFFFFF),
        surface = Color(0xFFFFFFFF),
        container = Color(0xFFF1F2F3),
        containerHigh = Color(0xFFE4E6E8),
        outline = Color(0xFFE4E6E8),
        ink = Color(0xFF17181A),
        inkSoft = Color(0xFF64676D),
        primary = Color(0xFF17181A),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFFFD83D),
        onPrimaryContainer = Color(0xFF17181A),
        success = Color(0xFF17181A),
        successContainer = Color(0xFFFFF3BF),
        highlight = Color(0xFFFFD83D),
        heroStart = Color(0xFFF1F2F3),
        heroEnd = Color(0xFFF1F2F3),
        onHero = Color(0xFF17181A),
        heroRing = Color(0xFF17181A),
        heroRingTrack = Color(0x2617181A),
        error = Color(0xFFC62828),
        rim = Color(0xFFE4E6E8),
        cardBorder = 1.dp,
        layout = HomeLayout.PLAIN,
        badge = Color(0xFFF1F2F3),
        onBadge = Color(0xFF17181A),
    )
    val PlainDark = BrandPalette(
        background = Color(0xFF0F1011),
        surface = Color(0xFF0F1011),
        container = Color(0xFF2A2C30),
        containerHigh = Color(0xFF3A3C42),
        outline = Color(0xFF34363B),
        ink = Color(0xFFF5F5F6),
        inkSoft = Color(0xFFAEB1B8),
        primary = Color(0xFFFFD83D),
        onPrimary = Color(0xFF17181A),
        primaryContainer = Color(0xFF453C12),
        onPrimaryContainer = Color(0xFFFFE98A),
        success = Color(0xFFFFD83D),
        successContainer = Color(0xFF3A3413),
        highlight = Color(0xFFFFD83D),
        heroStart = Color(0xFF1C1D20),
        heroEnd = Color(0xFF1C1D20),
        onHero = Color(0xFFF5F5F6),
        heroRing = Color(0xFFFFD83D),
        heroRingTrack = Color(0x33FFFFFF),
        error = Color(0xFFFFB4AB),
        rim = Color(0xFF34363B),
        cardBorder = 1.dp,
        layout = HomeLayout.PLAIN,
        badge = Color(0xFF2A2C30),
        onBadge = Color(0xFFF5F5F6),
    )
    val OnsenLight = BrandPalette(
        background = Color(0xFFF1F8F6),
        surface = Color(0xFFFFFFFF),
        container = Color(0xFFE4F1EE),
        containerHigh = Color(0xFFD3E6E3),
        outline = Color(0xFFDCECEA),
        ink = Color(0xFF17393B),
        inkSoft = Color(0xFF4C6E71),
        primary = Color(0xFFC94F30),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFDFF1EE),
        onPrimaryContainer = Color(0xFF17595C),
        success = Color(0xFF1F7A7B),
        successContainer = Color(0xFFFFF0D9),
        highlight = Color(0xFF2F9C9D),
        heroStart = Color(0xFFBFE4F0),
        heroEnd = Color(0xFFDDF2EA),
        onHero = Color(0xFF17393B),
        heroRing = Color(0xFF1F7A7B),
        heroRingTrack = Color(0x80FFFFFF),
        error = Color(0xFFB3261E),
        rim = Color(0xFF2F9C9D),
        cardBorder = 0.dp,
        layout = HomeLayout.ONSEN,
    )
    val OnsenDark = BrandPalette(
        background = Color(0xFF0D1F21),
        surface = Color(0xFF163033),
        container = Color(0xFF1E3E41),
        containerHigh = Color(0xFF2B5053),
        outline = Color(0xFF264649),
        ink = Color(0xFFE6F4F2),
        inkSoft = Color(0xFF9FC0BE),
        primary = Color(0xFFFF9A7D),
        onPrimary = Color(0xFF3A1409),
        primaryContainer = Color(0xFF1F4A4C),
        onPrimaryContainer = Color(0xFFBFE8E3),
        success = Color(0xFF7FD3CF),
        successContainer = Color(0xFF3A3222),
        highlight = Color(0xFF5CC4C2),
        heroStart = Color(0xFF18363F),
        heroEnd = Color(0xFF1C443F),
        onHero = Color(0xFFE6F4F2),
        heroRing = Color(0xFF7FD3CF),
        heroRingTrack = Color(0x33FFFFFF),
        error = Color(0xFFFFB4AB),
        rim = Color(0xFF5CC4C2),
        cardBorder = 0.dp,
        layout = HomeLayout.ONSEN,
    )
    val LunchboxLight = BrandPalette(
        background = Color(0xFFE6EBE3),
        surface = Color(0xFFFFFFFF),
        container = Color(0xFFEEF2EC),
        containerHigh = Color(0xFFDFE5DC),
        outline = Color(0xFFDFE5DC),
        ink = Color(0xFF1D2F27),
        inkSoft = Color(0xFF55655C),
        primary = Color(0xFF1F4A38),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFFFCF4A),
        onPrimaryContainer = Color(0xFF1D2F27),
        success = Color(0xFF1F4A38),
        successContainer = Color(0xFFFFE9B0),
        highlight = Color(0xFFFFCF4A),
        heroStart = Color(0xFFFFCF4A),
        heroEnd = Color(0xFFFFCF4A),
        onHero = Color(0xFF1D2F27),
        heroRing = Color(0xFF1F4A38),
        heroRingTrack = Color(0x331D2F27),
        error = Color(0xFFB3261E),
        rim = Color(0xFF1F4A38),
        cardBorder = 0.dp,
        sideCell = Color(0xFFA9DEF0),
        onSideCell = Color(0xFF17323D),
        mealsCell = Color(0xFFFFB79A),
        onMealsCell = Color(0xFF43200F),
    )
    val LunchboxDark = BrandPalette(
        background = Color(0xFF111814),
        surface = Color(0xFF1D2722),
        container = Color(0xFF28332D),
        containerHigh = Color(0xFF38463E),
        outline = Color(0xFF303D36),
        ink = Color(0xFFEEF5F0),
        inkSoft = Color(0xFFAAB9B0),
        primary = Color(0xFFFFCF4A),
        onPrimary = Color(0xFF1D2F27),
        primaryContainer = Color(0xFF4A3D12),
        onPrimaryContainer = Color(0xFFFFE7A3),
        success = Color(0xFFFFCF4A),
        successContainer = Color(0xFF4A3D12),
        highlight = Color(0xFFFFCF4A),
        heroStart = Color(0xFF4A3D12),
        heroEnd = Color(0xFF4A3D12),
        onHero = Color(0xFFFFF2CC),
        heroRing = Color(0xFFFFCF4A),
        heroRingTrack = Color(0x33FFFFFF),
        error = Color(0xFFFFB4AB),
        rim = Color(0xFF3B5548),
        cardBorder = 0.dp,
        sideCell = Color(0xFF1F4452),
        onSideCell = Color(0xFFD3F0FA),
        mealsCell = Color(0xFF5A3324),
        onMealsCell = Color(0xFFFFE0D2),
    )

    fun of(style: BrandStyle, dark: Boolean): BrandPalette = when (style) {
        BrandStyle.BENTO -> if (dark) BentoDark else BentoLight
        BrandStyle.LUNCHBOX -> if (dark) LunchboxDark else LunchboxLight
        BrandStyle.PLAIN -> if (dark) PlainDark else PlainLight
        BrandStyle.ONSEN -> if (dark) OnsenDark else OnsenLight
    }
}

/** 這個主題的用色，給主題選單畫預覽。 */
fun BrandStyle.palette(dark: Boolean): BrandPalette = Palettes.of(this, dark)
