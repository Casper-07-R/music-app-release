package com.koi.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// =========================================================================
// KOI — NOCTURNAL POND & SAKURA DAYLIGHT DESIGN TOKENS
// Exact Stitch Design System Palette (Midnight Koi dark + Sakura Daylight light)
// =========================================================================

// Shared Named Accents
val KoiOrange = Color(0xFFFF7A3D)
val Vermilion = Color(0xFFE8452C)
val RestrainedVermilion = Color(0xFFD9472B)
val SakuraVermilionPrimary = Color(0xFFC23B22)
val SubtleGold = Color(0xFFC9A45C)
val AquaticTeal = Color(0xFF3FA7A0)
val SakuraSuccessTeal = Color(0xFF2D7D77)
val WaterBlue = Color(0xFF8FB4C8)
val MoonlightPearl = Color(0xFFEEF0F4)

// Midnight Koi (Dark Theme) Tokens
val PondBlack = Color(0xFF0A1018)
val DeepIndigo = Color(0xFF141B2E)
val RaisedSurface = Color(0xFF1C2540)
val MidnightOnSurface = Color(0xFFF4EFE6)
val MidnightOnSurfaceVariant = Color(0xFFB8C0D0)
val MidnightOutline = Color(0xFF2A3552)
val MidnightTertiary = Color(0xFFD9A5B3)
val MidnightError = Color(0xFFFF6B57)

// Sakura Daylight (Light Theme) Tokens
val WarmIvory = Color(0xFFFAF6EE)
val SoftStone = Color(0xFFE9E4DA)
val LavenderMist = Color(0xFFF3EFF7)
val SakuraOnSurface = Color(0xFF1B1B22)
val SakuraOnSurfaceVariant = Color(0xFF4A4A54)
val SakuraOutline = Color(0xFFD4CFC4)
val SakuraTertiary = Color(0xFFE8C4CC)
val SakuraError = Color(0xFFC4331C)

enum class KoiThemeMode(val label: String) {
    MIDNIGHT_KOI("Midnight Koi"),
    SAKURA_DAYLIGHT("Sakura Day"),
    SYSTEM("System")
}

enum class KoiAccent(
    val label: String,
    val darkPrimary: Color,
    val lightPrimary: Color,
    val swatchColor: Color
) {
    KOHAKU_ORANGE(
        label = "Kohaku Orange",
        darkPrimary = KoiOrange,
        lightPrimary = SakuraVermilionPrimary,
        swatchColor = KoiOrange
    ),
    VERMILION(
        label = "Vermilion",
        darkPrimary = Vermilion,
        lightPrimary = RestrainedVermilion,
        swatchColor = Vermilion
    ),
    OGON_GOLD(
        label = "Ogon Gold",
        darkPrimary = SubtleGold,
        lightPrimary = Color(0xFF8C6B23),
        swatchColor = SubtleGold
    ),
    ASAGI_TEAL(
        label = "Asagi Teal",
        darkPrimary = AquaticTeal,
        lightPrimary = SakuraSuccessTeal,
        swatchColor = AquaticTeal
    )
}

@Immutable
data class KoiColors(
    val isDark: Boolean,
    val accent: KoiAccent,
    val primary: Color,
    val onPrimary: Color,
    val secondary: Color,
    val onSecondary: Color,
    val tertiary: Color,
    val onTertiary: Color,
    val surface: Color,
    val onSurface: Color,
    val surfaceContainer: Color,
    val surfaceContainerHigh: Color,
    val surfaceMist: Color,
    val onSurfaceVariant: Color,
    val outline: Color,
    val success: Color,
    val onSuccess: Color,
    val error: Color,
    val onError: Color,
    val koiOrange: Color = KoiOrange,
    val vermilion: Color = Vermilion,
    val subtleGold: Color = SubtleGold,
    val aquaticTeal: Color = AquaticTeal,
    val waterBlue: Color = WaterBlue,
    val moonlightPearl: Color = MoonlightPearl
)

fun buildMidnightKoiColors(accent: KoiAccent = KoiAccent.KOHAKU_ORANGE): KoiColors = KoiColors(
    isDark = true,
    accent = accent,
    primary = accent.darkPrimary,
    onPrimary = PondBlack,
    secondary = Vermilion,
    onSecondary = PondBlack,
    tertiary = MidnightTertiary,
    onTertiary = PondBlack,
    surface = PondBlack,
    onSurface = MidnightOnSurface,
    surfaceContainer = DeepIndigo,
    surfaceContainerHigh = RaisedSurface,
    surfaceMist = DeepIndigo,
    onSurfaceVariant = MidnightOnSurfaceVariant,
    outline = MidnightOutline,
    success = AquaticTeal,
    onSuccess = PondBlack,
    error = MidnightError,
    onError = PondBlack
)

fun buildSakuraDaylightColors(accent: KoiAccent = KoiAccent.KOHAKU_ORANGE): KoiColors = KoiColors(
    isDark = false,
    accent = accent,
    primary = accent.lightPrimary,
    onPrimary = Color.White,
    secondary = WaterBlue,
    onSecondary = SakuraOnSurface,
    tertiary = SakuraTertiary,
    onTertiary = SakuraOnSurface,
    surface = WarmIvory,
    onSurface = SakuraOnSurface,
    surfaceContainer = SoftStone,
    surfaceContainerHigh = LavenderMist,
    surfaceMist = LavenderMist,
    onSurfaceVariant = SakuraOnSurfaceVariant,
    outline = SakuraOutline,
    success = SakuraSuccessTeal,
    onSuccess = Color.White,
    error = SakuraError,
    onError = Color.White
)

// Editorial Genre / Koi Variety Accents
val GenrePop = KoiOrange
val GenreHipHop = Vermilion
val GenreRock = Color(0xFFD9472B)
val GenreIndie = AquaticTeal
val GenreDance = WaterBlue
val GenreWorkout = KoiOrange
val GenreChill = AquaticTeal
val GenreCountry = SubtleGold
val GenreRAndB = MidnightTertiary
val GenreJazz = WaterBlue
val GenreKPop = MidnightTertiary
val GenreAnime = KoiOrange

// Compatibility aliases for ViewModel & legacy references (resolved to Midnight Koi tokens)
val LotusCyanPrimary = KoiOrange
val LotusCyanBright = MoonlightPearl
val LotusCyanDeep = AquaticTeal
val LotusPink = Vermilion
val LotusPinkBright = KoiOrange
val LotusPinkDeep = Vermilion
val LotusEmerald = AquaticTeal
val LotusViolet = MidnightTertiary
val LotusGoldStamen = SubtleGold

val RogObsidian = PondBlack
val RogBlack = PondBlack
val RogSurfaceDark = DeepIndigo
val RogSurfaceMedium = RaisedSurface
val RogSurfaceHighlight = RaisedSurface
val RogSurfaceSubtle = PondBlack
val RogDivider = MidnightOutline

val LotusGlassCard = DeepIndigo
val LotusGlassCardElevated = RaisedSurface
val LotusGlassRow = Color.Transparent
val LotusGlassNav = DeepIndigo
val LotusCardBorder = MidnightOutline
val LotusPinkBorder = MidnightOutline

val RogCard = DeepIndigo
val RogCardSecondary = PondBlack
val RogBorderSubtle = MidnightOutline

val RogGoldBright = MoonlightPearl
val RogGoldPrimary = KoiOrange
val RogGoldChampagne = SubtleGold
val RogGoldDark = Vermilion
val RogGoldDim = RaisedSurface
val RogGoldGlow = KoiOrange
val RogGoldBorder = MidnightOutline
val RogGoldBorderBright = KoiOrange
val RogGoldMuted = RaisedSurface

val RogTextPrimary = MidnightOnSurface
val RogTextSecondary = MidnightOnSurfaceVariant
val RogTextMuted = MidnightOnSurfaceVariant
val RogTextGold = KoiOrange

val LotusButtonGradient = Brush.horizontalGradient(listOf(KoiOrange, KoiOrange))
val LotusCyanPinkBrush = Brush.linearGradient(listOf(KoiOrange, SubtleGold))
val LotusNavBorderBrush = Brush.horizontalGradient(listOf(MidnightOutline, MidnightOutline))
val LotusAppScrimBrush = Brush.verticalGradient(listOf(PondBlack, PondBlack))
val RogGoldGradient = Brush.horizontalGradient(listOf(KoiOrange, KoiOrange))
val LotusAccentGradient = Brush.horizontalGradient(listOf(KoiOrange, KoiOrange))
val RogGoldVerticalGradient = Brush.verticalGradient(listOf(KoiOrange, Vermilion))
val RogDarkDeckGradient = Brush.verticalGradient(listOf(DeepIndigo, PondBlack))
val RogCardGloss = Brush.linearGradient(listOf(RaisedSurface, DeepIndigo))
val RogGoldBorderBrush = Brush.linearGradient(listOf(MidnightOutline, MidnightOutline))
val RogHaloGlow = Brush.radialGradient(listOf(KoiOrange.copy(alpha = 0.14f), Color.Transparent))

val SpotifyGreen = KoiOrange
val SpotifyGreenPressed = Vermilion
val SpotifyBlack = PondBlack
val SpotifyPureBlack = PondBlack
val SpotifySurface = DeepIndigo
val SpotifySurfaceHighlight = RaisedSurface
val SpotifySurfaceSubtle = PondBlack
val SpotifyDivider = MidnightOutline

val SpotifyTextPrimary = MidnightOnSurface
val SpotifyTextSecondary = MidnightOnSurfaceVariant
val SpotifyTextMuted = MidnightOnSurfaceVariant

val LikedSongsGradientStart = MidnightTertiary
val LikedSongsGradientEnd = DeepIndigo
val DailyMixGradient1 = KoiOrange
val DailyMixGradient2 = AquaticTeal
