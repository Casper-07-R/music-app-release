package com.koi.ui.theme

import android.app.Activity
import android.provider.Settings
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

val KoiShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

val ExpressiveShapes = KoiShapes

object KoiSpacing {
    val GutterXs = 4.dp
    val GutterSm = 8.dp
    val GutterMd = 16.dp
    val GutterLg = 24.dp
    val GutterXl = 32.dp
    val Section = 40.dp
    val PageMargin = 20.dp
    val MinTouchTarget = 48.dp
}

object KoiMotion {
    val EaseOutCubic = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
    const val RIPPLE_TOUCH_MS = 280
    const val ARC_FOCUS_MS = 350
    const val PLAYER_EXPAND_MS = 420
}

@Composable
fun rememberPrefersReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        try {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        } catch (_: Exception) {
            false
        }
    }
}

val LocalKoiColors = staticCompositionLocalOf { buildMidnightKoiColors() }

object KoiTheme {
    val colors: KoiColors
        @Composable
        @ReadOnlyComposable
        get() = LocalKoiColors.current
}

@Composable
fun KoiTheme(
    themeMode: KoiThemeMode = KoiThemeMode.MIDNIGHT_KOI,
    accent: KoiAccent = KoiAccent.KOHAKU_ORANGE,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        KoiThemeMode.MIDNIGHT_KOI -> true
        KoiThemeMode.SAKURA_DAYLIGHT -> false
        KoiThemeMode.SYSTEM -> systemDark
    }

    val koiColors = remember(useDark, accent) {
        if (useDark) buildMidnightKoiColors(accent) else buildSakuraDaylightColors(accent)
    }

    val colorScheme = remember(koiColors) {
        if (koiColors.isDark) {
            darkColorScheme(
                primary = koiColors.primary,
                onPrimary = koiColors.onPrimary,
                primaryContainer = koiColors.surfaceContainerHigh,
                onPrimaryContainer = koiColors.onSurface,
                secondary = koiColors.secondary,
                onSecondary = koiColors.onSecondary,
                secondaryContainer = koiColors.surfaceContainer,
                onSecondaryContainer = koiColors.onSurface,
                tertiary = koiColors.tertiary,
                onTertiary = koiColors.onTertiary,
                background = koiColors.surface,
                onBackground = koiColors.onSurface,
                surface = koiColors.surface,
                onSurface = koiColors.onSurface,
                surfaceVariant = koiColors.surfaceContainer,
                onSurfaceVariant = koiColors.onSurfaceVariant,
                outline = koiColors.outline,
                outlineVariant = koiColors.outline,
                error = koiColors.error,
                onError = koiColors.onError
            )
        } else {
            lightColorScheme(
                primary = koiColors.primary,
                onPrimary = koiColors.onPrimary,
                primaryContainer = koiColors.surfaceContainer,
                onPrimaryContainer = koiColors.onSurface,
                secondary = koiColors.secondary,
                onSecondary = koiColors.onSecondary,
                secondaryContainer = koiColors.surfaceMist,
                onSecondaryContainer = koiColors.onSurface,
                tertiary = koiColors.tertiary,
                onTertiary = koiColors.onTertiary,
                background = koiColors.surface,
                onBackground = koiColors.onSurface,
                surface = koiColors.surface,
                onSurface = koiColors.onSurface,
                surfaceVariant = koiColors.surfaceContainer,
                onSurfaceVariant = koiColors.onSurfaceVariant,
                outline = koiColors.outline,
                outlineVariant = koiColors.outline,
                error = koiColors.error,
                onError = koiColors.onError
            )
        }
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.setDecorFitsSystemWindows(window, false)
                @Suppress("DEPRECATION")
                window.statusBarColor = Color.Transparent.toArgb()
                @Suppress("DEPRECATION")
                window.navigationBarColor = Color.Transparent.toArgb()
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !useDark
                controller.isAppearanceLightNavigationBars = !useDark
            }
        }
    }

    CompositionLocalProvider(LocalKoiColors provides koiColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = KoiTypography,
            shapes = KoiShapes,
            content = content
        )
    }
}

@Composable
fun SpotifyTheme(
    content: @Composable () -> Unit
) = KoiTheme(content = content)
