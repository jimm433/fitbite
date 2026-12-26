package app.fitbite.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/** 介面風格。預設是黑白黃的便當盒。 */
enum class BrandStyle(val label: String) {
    BENTO("黑白黃"),
    WARM("奶油暖調"),
    FOREST("森林質感"),
    FRESH("清新果凍"),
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
    /** 卡片用描邊而不是陰影。 */
    val outlined: Boolean = false,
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
        rim = Color(0xFF17181A),
        outlined = true,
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
        outlined = true,
    )
    val WarmLight = BrandPalette(
        background = Color(0xFFFBF6EE),
        surface = Color(0xFFFFFFFF),
        container = Color(0xFFF7EDE4),
        containerHigh = Color(0xFFF0E4D8),
        outline = Color(0xFFE9DDD0),
        ink = Color(0xFF2B2622),
        inkSoft = Color(0xFF7A6F66),
        primary = Color(0xFFC8603F),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFFCE6DC),
        onPrimaryContainer = Color(0xFF6E2C17),
        success = Color(0xFF5E8F6C),
        successContainer = Color(0xFFE3F0E6),
        highlight = Color(0xFFF2CC8F),
        heroStart = Color(0xFFFFE6D5),
        heroEnd = Color(0xFFFBF6EE),
        onHero = Color(0xFF2B2622),
        heroRing = Color(0xFFE07A5F),
        heroRingTrack = Color(0xFFF3E4D6),
        error = Color(0xFFB3261E),
    )
    val WarmDark = BrandPalette(
        background = Color(0xFF1A1614),
        surface = Color(0xFF241F1C),
        container = Color(0xFF2E2825),
        containerHigh = Color(0xFF39322E),
        outline = Color(0xFF4A413B),
        ink = Color(0xFFF6EEE6),
        inkSoft = Color(0xFFBDB1A7),
        primary = Color(0xFFF29A7F),
        onPrimary = Color(0xFF3A170B),
        primaryContainer = Color(0xFF4A2A1F),
        onPrimaryContainer = Color(0xFFFFDCCF),
        success = Color(0xFF9CC9A8),
        successContainer = Color(0xFF243328),
        highlight = Color(0xFFE5C083),
        heroStart = Color(0xFF3A2A22),
        heroEnd = Color(0xFF1A1614),
        onHero = Color(0xFFF6EEE6),
        heroRing = Color(0xFFF29A7F),
        heroRingTrack = Color(0xFF4A3A31),
        error = Color(0xFFF2B8B5),
    )
    val ForestLight = BrandPalette(
        background = Color(0xFFF4F1EA),
        surface = Color(0xFFFFFFFF),
        container = Color(0xFFE9EEE8),
        containerHigh = Color(0xFFDFE6DF),
        outline = Color(0xFFDAE0D9),
        ink = Color(0xFF1C2B25),
        inkSoft = Color(0xFF5F6D66),
        primary = Color(0xFF204E40),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFDDEAE2),
        onPrimaryContainer = Color(0xFF123228),
        success = Color(0xFF3F7A5E),
        successContainer = Color(0xFFDDEFE4),
        highlight = Color(0xFFC9A46A),
        heroStart = Color(0xFF204E40),
        heroEnd = Color(0xFF2D6654),
        onHero = Color(0xFFF4F1EA),
        heroRing = Color(0xFFD7B57A),
        heroRingTrack = Color(0x33FFFFFF),
        error = Color(0xFFB3261E),
    )
    val ForestDark = BrandPalette(
        background = Color(0xFF0F1714),
        surface = Color(0xFF16211C),
        container = Color(0xFF1E2B25),
        containerHigh = Color(0xFF27362F),
        outline = Color(0xFF34443C),
        ink = Color(0xFFEEF1EA),
        inkSoft = Color(0xFFA6B3AC),
        primary = Color(0xFF8CC7AC),
        onPrimary = Color(0xFF0D2A1F),
        primaryContainer = Color(0xFF1F3D31),
        onPrimaryContainer = Color(0xFFCFEBDD),
        success = Color(0xFF8CC7AC),
        successContainer = Color(0xFF1F3D31),
        highlight = Color(0xFFD7B57A),
        heroStart = Color(0xFF173B30),
        heroEnd = Color(0xFF204E40),
        onHero = Color(0xFFEEF1EA),
        heroRing = Color(0xFFD7B57A),
        heroRingTrack = Color(0x33FFFFFF),
        error = Color(0xFFF2B8B5),
    )
    val FreshLight = BrandPalette(
        background = Color(0xFFF5F7FB),
        surface = Color(0xFFFFFFFF),
        container = Color(0xFFEDF1F8),
        containerHigh = Color(0xFFE3E9F3),
        outline = Color(0xFFDDE3EE),
        ink = Color(0xFF1E2333),
        inkSoft = Color(0xFF656C80),
        primary = Color(0xFF3F74DB),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFE3EDFF),
        onPrimaryContainer = Color(0xFF16326B),
        success = Color(0xFF3E9A6B),
        successContainer = Color(0xFFDFF5E9),
        highlight = Color(0xFF7ED6A7),
        heroStart = Color(0xFFDDEBFF),
        heroEnd = Color(0xFFE3F8EE),
        onHero = Color(0xFF1E2333),
        heroRing = Color(0xFF5B8DEF),
        heroRingTrack = Color(0xFFFFFFFF),
        error = Color(0xFFB3261E),
    )
    val FreshDark = BrandPalette(
        background = Color(0xFF10131B),
        surface = Color(0xFF171B25),
        container = Color(0xFF1F2430),
        containerHigh = Color(0xFF282E3C),
        outline = Color(0xFF353C4C),
        ink = Color(0xFFEEF1F8),
        inkSoft = Color(0xFFA5ACBE),
        primary = Color(0xFF9DBBFF),
        onPrimary = Color(0xFF0F2556),
        primaryContainer = Color(0xFF233559),
        onPrimaryContainer = Color(0xFFD9E5FF),
        success = Color(0xFF8ED9B1),
        successContainer = Color(0xFF1E3A2C),
        highlight = Color(0xFF8ED9B1),
        heroStart = Color(0xFF1E2B45),
        heroEnd = Color(0xFF1B3330),
        onHero = Color(0xFFEEF1F8),
        heroRing = Color(0xFF9DBBFF),
        heroRingTrack = Color(0x33FFFFFF),
        error = Color(0xFFF2B8B5),
    )

    fun of(style: BrandStyle, dark: Boolean): BrandPalette = when (style) {
        BrandStyle.BENTO -> if (dark) BentoDark else BentoLight
        BrandStyle.WARM -> if (dark) WarmDark else WarmLight
        BrandStyle.FOREST -> if (dark) ForestDark else ForestLight
        BrandStyle.FRESH -> if (dark) FreshDark else FreshLight
    }
}

// 營養素
internal val Slate = Color(0xFF6F8396) // 蛋白質
internal val Clay = Color(0xFFB5836B) // 碳水
internal val Sand = Color(0xFFC9B37E) // 脂肪
