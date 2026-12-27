package app.fitbite.core.designsystem.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import app.fitbite.core.designsystem.R

/**
 * 內建 Noto Sans TC，收齊原字型的所有字：好友名字、自訂食物都是使用者自己打的，不能只收常用字。
 * 可變字型，一個檔案就有全部粗細（只留 400～600）。
 */
@OptIn(ExperimentalTextApi::class)
private fun noto(weight: FontWeight) =
    Font(R.font.noto_sans_tc, weight, variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)))

val NotoSansTc = FontFamily(noto(FontWeight.Normal), noto(FontWeight.Medium), noto(FontWeight.SemiBold))

/** 圓體粉圓，只有一種粗細；三種字重都指到同一個檔，避免系統自己加粗。
 * 粉圓本身沒有的罕用字由系統字型補上。 */
val Huninn = FontFamily(
    Font(R.font.huninn_regular, FontWeight.Normal),
    Font(R.font.huninn_regular, FontWeight.Medium),
    Font(R.font.huninn_regular, FontWeight.SemiBold),
)

/** 對戰畫面的像素字，只收對戰會用到的字（tools/font/gen_pixel_font.py），其他字由系統字型補上。字級用 12 的倍數最清楚。 */
val FusionPixel = FontFamily(Font(R.font.fusion_pixel))

private fun style(weight: FontWeight, size: Int, line: Int, spacing: Double = 0.0) = TextStyle(
    fontFamily = NotoSansTc,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = line.sp,
    letterSpacing = spacing.sp,
)

internal val FitBiteTypography = Typography(
    displayLarge = style(FontWeight.Medium, 52, 56, -1.5),
    displayMedium = style(FontWeight.Medium, 40, 46, -1.0),
    displaySmall = style(FontWeight.Medium, 32, 38, -0.5),
    headlineLarge = style(FontWeight.SemiBold, 30, 38, -0.3),
    headlineMedium = style(FontWeight.SemiBold, 26, 34, -0.2),
    headlineSmall = style(FontWeight.SemiBold, 22, 30),
    titleLarge = style(FontWeight.SemiBold, 20, 28),
    titleMedium = style(FontWeight.Medium, 16, 24),
    titleSmall = style(FontWeight.Medium, 14, 20),
    bodyLarge = style(FontWeight.Normal, 16, 24),
    bodyMedium = style(FontWeight.Normal, 14, 22),
    bodySmall = style(FontWeight.Normal, 12, 18),
    labelLarge = style(FontWeight.Medium, 15, 20, 0.2),
    labelMedium = style(FontWeight.Medium, 13, 18, 0.3),
    labelSmall = style(FontWeight.Medium, 11, 16, 0.4),
)

/** 換一套字型，字級不變。 */
internal fun Typography.withFamily(family: FontFamily): Typography = copy(
    displayLarge = displayLarge.copy(fontFamily = family),
    displayMedium = displayMedium.copy(fontFamily = family),
    displaySmall = displaySmall.copy(fontFamily = family),
    headlineLarge = headlineLarge.copy(fontFamily = family),
    headlineMedium = headlineMedium.copy(fontFamily = family),
    headlineSmall = headlineSmall.copy(fontFamily = family),
    titleLarge = titleLarge.copy(fontFamily = family),
    titleMedium = titleMedium.copy(fontFamily = family),
    titleSmall = titleSmall.copy(fontFamily = family),
    bodyLarge = bodyLarge.copy(fontFamily = family),
    bodyMedium = bodyMedium.copy(fontFamily = family),
    bodySmall = bodySmall.copy(fontFamily = family),
    labelLarge = labelLarge.copy(fontFamily = family),
    labelMedium = labelMedium.copy(fontFamily = family),
    labelSmall = labelSmall.copy(fontFamily = family),
)

internal val RoundedTypography = FitBiteTypography.withFamily(Huninn)
