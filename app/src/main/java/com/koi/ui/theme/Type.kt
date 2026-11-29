package com.koi.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.koi.ui.R

// Editorial Headings: Playfair Display (400, 500, 700)
val PlayfairDisplayFontFamily = FontFamily(
    Font(R.font.playfair_regular, FontWeight.Normal),
    Font(R.font.playfair_medium, FontWeight.Medium),
    Font(R.font.playfair_bold, FontWeight.Bold)
)

// Functional UI & Track Rows: Manrope (400, 500, 700)
val ManropeFontFamily = FontFamily(
    Font(R.font.manrope_regular, FontWeight.Normal),
    Font(R.font.manrope_medium, FontWeight.Medium),
    Font(R.font.manrope_bold, FontWeight.Bold)
)

// Decorative Japanese Accents: Noto Sans JP (500)
val JpAccentFontFamily = FontFamily(
    Font(R.font.noto_sans_jp_medium, FontWeight.Normal),
    Font(R.font.noto_sans_jp_medium, FontWeight.Medium),
    Font(R.font.noto_sans_jp_medium, FontWeight.Bold)
)

// Backward-compatible alias mapped to Manrope
val CircularFontFamily = ManropeFontFamily

fun TextStyle.tabularNums(): TextStyle = copy(fontFeatureSettings = "tnum")

object KoiTypeTokens {
    val DisplayLg = TextStyle(
        fontFamily = PlayfairDisplayFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 40.sp,
        lineHeight = 46.sp,
        letterSpacing = (-0.5).sp
    )
    val DisplayLgMobile = TextStyle(
        fontFamily = PlayfairDisplayFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.25).sp
    )
    val HeadlineLg = TextStyle(
        fontFamily = PlayfairDisplayFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.2).sp
    )
    val HeadlineMd = TextStyle(
        fontFamily = PlayfairDisplayFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = 0.sp
    )
    val TitleLg = TextStyle(
        fontFamily = ManropeFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.sp
    )
    val TitleMd = TextStyle(
        fontFamily = ManropeFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.sp
    )
    val BodyLg = TextStyle(
        fontFamily = ManropeFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.sp
    )
    val BodyMd = TextStyle(
        fontFamily = ManropeFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp
    )
    val LabelLg = TextStyle(
        fontFamily = ManropeFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp
    )
    val LabelMd = TextStyle(
        fontFamily = ManropeFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.2.sp
    )
    val JpAccent = TextStyle(
        fontFamily = JpAccentFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 1.5.sp
    )
}

val KoiTypography = Typography(
    displayLarge = KoiTypeTokens.DisplayLg,
    displayMedium = KoiTypeTokens.DisplayLgMobile,
    headlineLarge = KoiTypeTokens.HeadlineLg,
    headlineMedium = KoiTypeTokens.HeadlineMd,
    titleLarge = KoiTypeTokens.TitleLg,
    titleMedium = KoiTypeTokens.TitleMd,
    bodyLarge = KoiTypeTokens.BodyLg,
    bodyMedium = KoiTypeTokens.BodyMd,
    bodySmall = KoiTypeTokens.LabelMd,
    labelLarge = KoiTypeTokens.LabelLg,
    labelMedium = KoiTypeTokens.LabelMd,
    labelSmall = KoiTypeTokens.LabelMd
)

val SpotifyTypography = KoiTypography
