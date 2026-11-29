package com.koi.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.koi.ui.theme.AquaticTeal
import com.koi.ui.theme.KoiAccent
import com.koi.ui.theme.KoiColors
import com.koi.ui.theme.KoiOrange
import com.koi.ui.theme.KoiTheme
import com.koi.ui.theme.MoonlightPearl
import com.koi.ui.theme.PondBlack
import com.koi.ui.theme.SubtleGold
import com.koi.ui.theme.Vermilion
import com.koi.ui.theme.rememberPrefersReducedMotion
import kotlin.math.cos
import kotlin.math.sin

/**
 * Custom Koi crescent moon emblem from Stitch Screen 01 (Splash).
 */
@Composable
fun KoiCrescentEmblem(
    modifier: Modifier = Modifier,
    moonColor: Color = MoonlightPearl,
    koiColor: Color = KoiOrange,
    eyeCutoutColor: Color = PondBlack
) {
    Canvas(modifier = modifier) {
        val sx = size.width / 96f
        val sy = size.height / 96f

        // Crescent moon path (M56 20 a24 24 0 1 0 20 37.5 A20 20 0 0 1 56 20 z)
        val moonPath = Path().apply {
            val outerRect = Rect(
                left = 20f * sx,
                top = 20f * sy,
                right = 68f * sx,
                bottom = 68f * sy
            )
            // Outer arc from top-ish right around left and bottom
            moveTo(56f * sx, 20f * sy)
            arcTo(
                rect = outerRect,
                startAngleDegrees = -60f,
                sweepAngleDegrees = -255f,
                forceMoveTo = false
            )
            // Inner crescent curve back to start
            val innerRect = Rect(
                left = 40f * sx,
                top = 18f * sy,
                right = 80f * sx,
                bottom = 58f * sy
            )
            arcTo(
                rect = innerRect,
                startAngleDegrees = 95f,
                sweepAngleDegrees = 165f,
                forceMoveTo = false
            )
            close()
        }
        drawPath(
            path = moonPath,
            color = moonColor,
            style = Stroke(
                width = 2.2f * minOf(sx, sy),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )

        // Graceful curled koi silhouette (scaled to 96x96 viewport)
        val koiPath = Path().apply {
            moveTo(26f * sx, 58f * sy)
            cubicTo(30f * sx, 44f * sy, 42f * sx, 34f * sy, 56f * sx, 32f * sy)
            cubicTo(63f * sx, 31f * sy, 69f * sx, 33f * sy, 72f * sx, 36f * sy)
            cubicTo(69f * sx, 39f * sy, 64f * sx, 41f * sy, 57f * sx, 42f * sy)
            cubicTo(46f * sx, 44f * sy, 38f * sx, 51f * sy, 35f * sx, 61f * sy)
            lineTo(30f * sx, 69f * sy)
            lineTo(28f * sx, 63f * sy)
            lineTo(22f * sx, 61f * sy)
            close()
        }
        drawPath(path = koiPath, color = koiColor)

        // Subtle gill/dorsal detail line
        val detail = Path().apply {
            moveTo(40f * sx, 43f * sy)
            quadraticTo(43.5f * sx, 40f * sy, 47f * sx, 40f * sy)
        }
        drawPath(
            path = detail,
            color = eyeCutoutColor,
            style = Stroke(width = 1.5f * minOf(sx, sy), cap = StrokeCap.Round)
        )
    }
}

/**
 * Tiny swimming koi glyph used for bottom navigation active indicator, orbiting koi, and loader.
 */
@Composable
fun SwimmingKoiGlyph(
    modifier: Modifier = Modifier,
    color: Color = KoiTheme.colors.primary,
    isFlatNavIndicator: Boolean = false
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            if (isFlatNavIndicator) {
                // M2 4 c4-3 10-3 14 0 l4-2 -1 2 1 2 -4-2 c-4 3-10 3-14 0 z on 24x8
                val sx = w / 24f
                val sy = h / 8f
                moveTo(2f * sx, 4f * sy)
                cubicTo(6f * sx, 1f * sy, 12f * sx, 1f * sy, 16f * sx, 4f * sy)
                lineTo(20f * sx, 2f * sy)
                lineTo(19f * sx, 4f * sy)
                lineTo(20f * sx, 6f * sy)
                lineTo(16f * sx, 4f * sy)
                cubicTo(12f * sx, 7f * sy, 6f * sx, 7f * sy, 2f * sx, 4f * sy)
                close()
            } else {
                // M4 12 c4-4 10-4 14 0 l3-2 -1 2 1 2 -3-2 c-4 4-10 4-14 0 z on 24x24
                val sx = w / 24f
                val sy = h / 24f
                moveTo(4f * sx, 12f * sy)
                cubicTo(8f * sx, 8f * sy, 14f * sx, 8f * sy, 18f * sx, 12f * sy)
                lineTo(21f * sx, 10f * sy)
                lineTo(20f * sx, 12f * sy)
                lineTo(21f * sx, 14f * sy)
                lineTo(18f * sx, 12f * sy)
                cubicTo(14f * sx, 16f * sy, 8f * sx, 16f * sy, 4f * sx, 12f * sy)
                close()
            }
        }
        drawPath(path = path, color = color)
    }
}

/**
 * Custom Koi fish-shaped scrubber thumb from Screens 11 & 12 (nose pointing right along playback progress).
 */
@Composable
fun KoiScrubberThumb(
    modifier: Modifier = Modifier,
    color: Color = KoiTheme.colors.primary,
    tailSway: Float = 0f
) {
    Canvas(modifier = modifier) {
        val sx = size.width / 24f
        val sy = size.height / 14f
        val wag = tailSway.coerceIn(-2.5f, 2.5f)
        val path = Path().apply {
            // Head at right (21, 7) swimming left-to-right, flexible forked tail at left
            moveTo(21f * sx, 7f * sy)
            cubicTo(18f * sx, 2.8f * sy, 12f * sx, (3f + wag * 0.45f) * sy, 8f * sx, (7f + wag * 0.65f) * sy)
            lineTo(3f * sx, (3.8f + wag) * sy)
            lineTo(4.8f * sx, (7f + wag * 0.85f) * sy)
            lineTo(3f * sx, (10.2f + wag) * sy)
            lineTo(8f * sx, (7f + wag * 0.65f) * sy)
            cubicTo(12f * sx, (11f + wag * 0.45f) * sy, 18f * sx, 11.2f * sy, 21f * sx, 7f * sy)
            close()
        }
        drawPath(path = path, color = color)
    }
}

/**
 * Screen 16: Missing-artwork Koi-scale (Seigaiha) placeholder.
 */
@Composable
fun KoiScalePlaceholder(
    modifier: Modifier = Modifier,
    bgColor: Color = KoiTheme.colors.surfaceContainerHigh,
    strokeColor: Color = KoiTheme.colors.subtleGold.copy(alpha = 0.50f)
) {
    Canvas(
        modifier = modifier.background(bgColor)
    ) {
        val sx = size.width / 48f
        val sy = size.height / 48f
        val s = minOf(sx, sy)
        val stroke = Stroke(width = 1.5f * s, cap = StrokeCap.Round)

        // Three overlapping scale arcs matching Stitch Screen 16 SVG
        drawArc(
            color = strokeColor,
            startAngle = 0f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(0f, 4f * sy),
            size = Size(24f * sx, 24f * sy),
            style = stroke
        )
        drawArc(
            color = strokeColor,
            startAngle = 0f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(24f * sx, 4f * sy),
            size = Size(24f * sx, 24f * sy),
            style = stroke
        )
        drawArc(
            color = strokeColor,
            startAngle = 0f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(12f * sx, 16f * sy),
            size = Size(24f * sx, 24f * sy),
            style = stroke
        )
    }
}

/**
 * Screen 16: Koi-swimming loader inside a calm ripple ring (respects reduced motion).
 */
@Composable
fun KoiSwimmingLoader(
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    color: Color = KoiTheme.colors.primary
) {
    val reducedMotion = rememberPrefersReducedMotion()
    val angle = if (reducedMotion) {
        0f
    } else {
        val inf = rememberInfiniteTransition(label = "koiLoader")
        val anim by inf.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2400, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "koiSpin"
        )
        anim
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .border(1.dp, color.copy(alpha = 0.40f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size * 0.56f)) {
            rotate(degrees = angle) {
                val sx = this.size.width / 24f
                val sy = this.size.height / 24f
                val path = Path().apply {
                    moveTo(4f * sx, 12f * sy)
                    cubicTo(8f * sx, 8f * sy, 14f * sx, 8f * sy, 18f * sx, 12f * sy)
                    lineTo(21f * sx, 10f * sy)
                    lineTo(20f * sx, 12f * sy)
                    lineTo(21f * sx, 14f * sy)
                    lineTo(18f * sx, 12f * sy)
                    cubicTo(14f * sx, 16f * sy, 8f * sx, 16f * sy, 4f * sx, 12f * sy)
                    close()
                }
                drawPath(path = path, color = color)
            }
        }
    }
}

/**
 * Screen 06: Unique Koi-pattern generative artwork for playlists without a custom cover photo.
 */
@Composable
fun KoiPatternArtwork(
    variantIndex: Int,
    modifier: Modifier = Modifier,
    isLikedSongs: Boolean = false
) {
    val colors = KoiTheme.colors
    Canvas(
        modifier = modifier.background(colors.surfaceContainerHigh)
    ) {
        val sx = size.width / 120f
        val sy = size.height / 120f
        val minScale = minOf(sx, sy)

        if (isLikedSongs) {
            // Liked Songs pattern: Subtle Gold lotus/wave curve + Muted Sakura pearl center
            val wave = Path().apply {
                moveTo(20f * sx, 60f * sy)
                cubicTo(40f * sx, 34f * sy, 80f * sx, 34f * sy, 100f * sx, 60f * sy)
                cubicTo(80f * sx, 86f * sy, 40f * sx, 86f * sy, 20f * sx, 60f * sy)
                close()
            }
            drawPath(
                path = wave,
                color = SubtleGold,
                style = Stroke(width = 1.6f * minScale)
            )
            drawCircle(
                color = colors.tertiary,
                radius = 12f * minScale,
                center = Offset(60f * sx, 60f * sy)
            )
            return@Canvas
        }

        when (Math.floorMod(variantIndex, 3)) {
            0 -> {
                // Kohaku koi-pattern: ripple ring + koi orange curve + pearl dot
                drawCircle(
                    color = colors.outline,
                    radius = 42f * minScale,
                    center = Offset(60f * sx, 60f * sy),
                    style = Stroke(width = 1.2f * minScale)
                )
                val koi = Path().apply {
                    moveTo(24f * sx, 72f * sy)
                    cubicTo(36f * sx, 50f * sy, 60f * sx, 42f * sy, 82f * sx, 50f * sy)
                    cubicTo(92f * sx, 54f * sy, 96f * sx, 62f * sy, 92f * sx, 68f * sy)
                    cubicTo(86f * sx, 66f * sy, 80f * sx, 66f * sy, 74f * sx, 70f * sy)
                    cubicTo(62f * sx, 78f * sy, 46f * sx, 80f * sy, 24f * sx, 72f * sy)
                    close()
                }
                drawPath(path = koi, color = colors.primary)
                drawCircle(
                    color = colors.onSurface,
                    radius = 6f * minScale,
                    center = Offset(72f * sx, 56f * sy)
                )
            }
            1 -> {
                // Asagi koi-pattern: concentric teal ripples + sleek swimming crescent
                drawCircle(
                    color = AquaticTeal.copy(alpha = 0.35f),
                    radius = 38f * minScale,
                    center = Offset(60f * sx, 60f * sy),
                    style = Stroke(width = 1.2f * minScale)
                )
                drawCircle(
                    color = AquaticTeal.copy(alpha = 0.65f),
                    radius = 24f * minScale,
                    center = Offset(60f * sx, 60f * sy),
                    style = Stroke(width = 1.2f * minScale)
                )
                val koi = Path().apply {
                    moveTo(84f * sx, 44f * sy)
                    cubicTo(74f * sx, 64f * sy, 52f * sx, 74f * sy, 30f * sx, 68f * sy)
                    cubicTo(38f * sx, 56f * sy, 52f * sx, 44f * sy, 84f * sx, 44f * sy)
                    close()
                }
                drawPath(path = koi, color = AquaticTeal)
            }
            else -> {
                // Vermilion & Pearl geometric pond stepping stones
                drawCircle(
                    color = Vermilion.copy(alpha = 0.85f),
                    radius = 16f * minScale,
                    center = Offset(44f * sx, 48f * sy)
                )
                drawCircle(
                    color = if (colors.isDark) MoonlightPearl else colors.onSurfaceVariant,
                    radius = 20f * minScale,
                    center = Offset(74f * sx, 72f * sy),
                    style = Stroke(width = 1.5f * minScale)
                )
            }
        }
    }
}

/**
 * Custom 2dp-stroke vector icons matching the Stitch HTML SVG iconography (24x24 grid).
 */
@Composable
fun KoiNavIcon(
    tab: com.koi.ui.model.NavigationTab,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val sx = size.width / 24f
        val sy = size.height / 24f
        val sw = 2f * minOf(sx, sy)
        val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)

        when (tab) {
            com.koi.ui.model.NavigationTab.HOME -> {
                val p = Path().apply {
                    moveTo(3f * sx, 10.5f * sy)
                    lineTo(12f * sx, 3f * sy)
                    lineTo(21f * sx, 10.5f * sy)
                    lineTo(21f * sx, 20f * sy)
                    arcTo(
                        Rect(19f * sx, 19f * sy, 21f * sx, 21f * sy),
                        0f, 90f, false
                    )
                    lineTo(15f * sx, 21f * sy)
                    lineTo(15f * sx, 15f * sy)
                    lineTo(9f * sx, 15f * sy)
                    lineTo(9f * sx, 21f * sy)
                    lineTo(4f * sx, 21f * sy)
                    arcTo(
                        Rect(3f * sx, 19f * sy, 5f * sx, 21f * sy),
                        90f, 90f, false
                    )
                    close()
                }
                drawPath(p, tint, style = stroke)
            }
            com.koi.ui.model.NavigationTab.SEARCH -> {
                drawCircle(
                    color = tint,
                    radius = 7f * minOf(sx, sy),
                    center = Offset(11f * sx, 11f * sy),
                    style = stroke
                )
                drawLine(
                    color = tint,
                    start = Offset(20f * sx, 20f * sy),
                    end = Offset(16.5f * sx, 16.5f * sy),
                    strokeWidth = sw,
                    cap = StrokeCap.Round
                )
            }
            com.koi.ui.model.NavigationTab.YOUR_LIBRARY -> {
                // Clean 2dp library frame with musical note matching Screen 03..06 SVG
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(4f * sx, 3f * sy),
                    size = Size(16f * sx, 18f * sy),
                    cornerRadius = CornerRadius(2f * sx, 2f * sy),
                    style = stroke
                )
                val note = Path().apply {
                    moveTo(9f * sx, 17f * sy)
                    lineTo(9f * sx, 8f * sy)
                    lineTo(16f * sx, 6.5f * sy)
                    lineTo(16f * sx, 15f * sy)
                }
                drawPath(note, tint, style = stroke)
            }
            com.koi.ui.model.NavigationTab.SETTINGS -> {
                drawCircle(
                    color = tint,
                    radius = 3.2f * minOf(sx, sy),
                    center = Offset(12f * sx, 12f * sy),
                    style = stroke
                )
                drawCircle(
                    color = tint,
                    radius = 7.8f * minOf(sx, sy),
                    center = Offset(12f * sx, 12f * sy),
                    style = stroke
                )
                for (deg in 0 until 360 step 45) {
                    val rad = Math.toRadians(deg.toDouble())
                    val r1 = 8.2f * minOf(sx, sy)
                    val r2 = 10.4f * minOf(sx, sy)
                    drawLine(
                        color = tint,
                        start = Offset(
                            12f * sx + (r1 * kotlin.math.cos(rad)).toFloat(),
                            12f * sy + (r1 * kotlin.math.sin(rad)).toFloat()
                        ),
                        end = Offset(
                            12f * sx + (r2 * kotlin.math.cos(rad)).toFloat(),
                            12f * sy + (r2 * kotlin.math.sin(rad)).toFloat()
                        ),
                        strokeWidth = sw,
                        cap = StrokeCap.Round
                    )
                }
            }
            com.koi.ui.model.NavigationTab.PROFILE -> {
                drawCircle(
                    color = tint,
                    radius = 4f * minOf(sx, sy),
                    center = Offset(12f * sx, 8f * sy),
                    style = stroke
                )
                val arc = Path().apply {
                    moveTo(5f * sx, 20f * sy)
                    cubicTo(5f * sx, 15.5f * sy, 8.5f * sx, 14f * sy, 12f * sx, 14f * sy)
                    cubicTo(15.5f * sx, 14f * sy, 19f * sx, 15.5f * sy, 19f * sx, 20f * sy)
                }
                drawPath(arc, tint, style = stroke)
            }
        }
    }
}

/**
 * Returns the darker crimson/accent pigment paired with [KoiColors.primary]
 * for Kohaku/Sanke Koi dorsal shading.
 */
fun KoiColors.koiHiDeepColor(): Color = when (accent) {
    KoiAccent.KOHAKU_ORANGE -> lerp(vermilion, Color(0xFFA8200D), 0.35f)
    KoiAccent.VERMILION -> lerp(vermilion, Color(0xFF8C1909), 0.35f)
    else -> lerp(primary, Color.Black, 0.24f)
}

private fun DrawScope.drawKoiEye(center: Offset, radiusPx: Float) {
    drawCircle(
        color = Color(0xFFE8C87A),
        radius = radiusPx,
        center = center
    )
    drawCircle(
        color = Color(0xFF0A0D14),
        radius = radiusPx * 0.72f,
        center = center
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.92f),
        radius = (radiusPx * 0.28f).coerceAtLeast(0.6f),
        center = Offset(center.x - radiusPx * 0.24f, center.y - radiusPx * 0.24f)
    )
}

private fun DrawScope.drawKoiFinVeil(
    path: Path,
    baseColor: Color,
    tipColor: Color,
    outlineColor: Color,
    gradStart: Offset,
    gradEnd: Offset,
    rayLines: List<Pair<Offset, Offset>>,
    strokePx: Float
) {
    drawPath(
        path = path,
        brush = Brush.linearGradient(
            colors = listOf(baseColor, tipColor),
            start = gradStart,
            end = gradEnd
        )
    )
    val rayColor = outlineColor.copy(alpha = 0.20f)
    rayLines.forEach { (start, end) ->
        drawLine(
            color = rayColor,
            start = start,
            end = end,
            strokeWidth = (strokePx * 0.65f).coerceAtLeast(0.6f),
            cap = StrokeCap.Round
        )
    }
    drawPath(
        path = path,
        color = outlineColor.copy(alpha = 0.30f),
        style = Stroke(width = strokePx, join = StrokeJoin.Round)
    )
}

/**
 * Draws a top-down naturalistic Kohaku/Sanke Koi carp facing +X within
 * [left, top, width, height], complete with undulating spine, fanning
 * pectoral/pelvic/caudal veil fins, pearl-to-vermilion markings, barbels, and eyes.
 */
fun DrawScope.drawRealisticTopDownKoi(
    hiPrimaryColor: Color,
    hiDeepColor: Color,
    width: Float = size.width,
    height: Float = size.height,
    left: Float = 0f,
    top: Float = 0f,
    pearlColor: Color = Color(0xFFFAF6EE),
    outlineColor: Color = Color(0xFF141824),
    isDarkSurface: Boolean = true,
    swimTimeSec: Float = 0f,
    motionWeight: Float = 1f,
    patternVariant: Int = 0
) {
    val sx = width / 28f
    val sy = height / 24f
    val s = minOf(sx, sy)
    fun px(x: Float) = left + x * sx
    fun py(y: Float) = top + y * sy

    val wave = swimTimeSec * 8.5f
    val shoulderFlex = sin(wave + 0.6f) * 0.38f * motionWeight
    val midFlex = sin(wave - 0.5f) * 1.05f * motionWeight
    val peduncleFlex = sin(wave - 1.5f) * 1.95f * motionWeight
    val tailTipFlex = sin(wave - 2.3f) * 2.85f * motionWeight
    val finBeat = cos(wave) * 0.70f * motionWeight
    val strokePx = (0.48f * s).coerceAtLeast(0.75f)

    // 1. Swept-back snout whisker barbels (curving gracefully beside cheeks, not forward antennae)
    val barbelStroke = (0.36f * s).coerceAtLeast(0.65f)
    val barbelColor = if (isDarkSurface) {
        Color(0xFFE7C78C).copy(alpha = 0.72f)
    } else {
        outlineColor.copy(alpha = 0.45f)
    }
    listOf(-1f, 1f).forEach { dir ->
        val barbel = Path().apply {
            moveTo(px(24.8f), py(12f + dir * 1.0f))
            quadraticTo(
                px(25.2f), py(12f + dir * 2.15f),
                px(23.7f), py(12f + dir * 2.75f)
            )
        }
        drawPath(
            path = barbel,
            color = barbelColor,
            style = Stroke(width = barbelStroke, cap = StrokeCap.Round)
        )
    }

    // 2. Paired fanning pectoral fins (drawn underneath gill shoulder)
    listOf(-1f, 1f).forEach { dir ->
        val rootY = if (dir < 0f) 8.7f else 15.3f
        val fanY = 12f + dir * (9.7f + finBeat)
        val tipY = 12f + dir * (8.2f + finBeat * 0.75f)
        val finPath = Path().apply {
            moveTo(px(19.7f), py(rootY + shoulderFlex))
            cubicTo(
                px(18.5f), py(12f + dir * (7.4f + finBeat * 0.6f)),
                px(15.2f), py(fanY),
                px(12.2f), py(tipY + midFlex * 0.2f)
            )
            cubicTo(
                px(11.6f), py(12f + dir * 6.0f),
                px(13.8f), py(12f + dir * 4.2f + shoulderFlex),
                px(15.9f), py(12f + dir * 2.8f + midFlex * 0.35f)
            )
            close()
        }
        drawKoiFinVeil(
            path = finPath,
            baseColor = hiPrimaryColor.copy(alpha = 0.44f),
            tipColor = pearlColor.copy(alpha = 0.78f),
            outlineColor = outlineColor,
            gradStart = Offset(px(18.5f), py(rootY + shoulderFlex)),
            gradEnd = Offset(px(12.8f), py(tipY)),
            rayLines = listOf(
                Offset(px(17.8f), py(rootY + shoulderFlex)) to Offset(px(13.6f), py(12f + dir * 7.6f)),
                Offset(px(17.0f), py(rootY + shoulderFlex)) to Offset(px(13.2f), py(12f + dir * 6.0f))
            ),
            strokePx = strokePx * 0.85f
        )
    }

    // 3. Smaller trailing pelvic fins
    listOf(-1f, 1f).forEach { dir ->
        val pelvic = Path().apply {
            moveTo(px(13.3f), py(12f + dir * 3.0f + midFlex))
            cubicTo(
                px(11.8f), py(12f + dir * 5.3f + midFlex),
                px(10.1f), py(12f + dir * 5.0f + peduncleFlex * 0.4f),
                px(9.7f), py(12f + dir * 3.8f + peduncleFlex * 0.6f)
            )
            lineTo(px(11.6f), py(12f + dir * 2.2f + midFlex * 0.8f))
            close()
        }
        drawPath(path = pelvic, color = pearlColor.copy(alpha = 0.56f))
    }

    // 4. Flowing bilobed veil caudal (tail) fin
    val tailPath = Path().apply {
        moveTo(px(8.0f), py(10.8f + peduncleFlex))
        cubicTo(
            px(5.4f), py(7.9f + peduncleFlex * 0.75f),
            px(2.4f), py(6.0f + tailTipFlex),
            px(1.2f), py(7.3f + tailTipFlex)
        )
        cubicTo(
            px(1.8f), py(9.5f + tailTipFlex * 0.9f),
            px(3.9f), py(11.1f + tailTipFlex * 0.85f),
            px(4.7f), py(12.0f + tailTipFlex * 0.80f)
        )
        cubicTo(
            px(3.9f), py(12.9f + tailTipFlex * 0.85f),
            px(1.8f), py(14.5f + tailTipFlex * 0.9f),
            px(1.2f), py(16.7f + tailTipFlex)
        )
        cubicTo(
            px(2.4f), py(18.0f + tailTipFlex),
            px(5.4f), py(16.1f + peduncleFlex * 0.75f),
            px(8.0f), py(13.2f + peduncleFlex)
        )
        close()
    }
    drawKoiFinVeil(
        path = tailPath,
        baseColor = hiPrimaryColor.copy(alpha = 0.85f),
        tipColor = pearlColor.copy(alpha = 0.66f),
        outlineColor = outlineColor,
        gradStart = Offset(px(8.0f), py(12.0f + peduncleFlex)),
        gradEnd = Offset(px(1.4f), py(12.0f + tailTipFlex)),
        rayLines = listOf(
            Offset(px(7.4f), py(11.3f + peduncleFlex)) to Offset(px(2.4f), py(8.3f + tailTipFlex)),
            Offset(px(7.4f), py(12.0f + peduncleFlex)) to Offset(px(4.6f), py(12.0f + tailTipFlex * 0.8f)),
            Offset(px(7.4f), py(12.7f + peduncleFlex)) to Offset(px(2.4f), py(15.7f + tailTipFlex))
        ),
        strokePx = strokePx * 0.85f
    )

    // 5. Organic broad-shouldered carp body silhouette
    val bodyPath = Path().apply {
        moveTo(px(25.3f), py(12.0f))
        cubicTo(
            px(25.3f), py(9.3f),
            px(21.8f), py(7.4f + shoulderFlex),
            px(17.9f), py(7.5f + shoulderFlex)
        )
        cubicTo(
            px(13.9f), py(7.6f + midFlex),
            px(10.3f), py(9.7f + peduncleFlex * 0.7f),
            px(7.5f), py(10.8f + peduncleFlex)
        )
        lineTo(px(7.5f), py(13.2f + peduncleFlex))
        cubicTo(
            px(10.3f), py(14.3f + peduncleFlex * 0.7f),
            px(13.9f), py(16.4f + midFlex),
            px(17.9f), py(16.5f + shoulderFlex)
        )
        cubicTo(
            px(21.8f), py(16.6f + shoulderFlex),
            px(25.3f), py(14.7f),
            px(25.3f), py(12.0f)
        )
        close()
    }

    clipPath(bodyPath) {
        // Shiro pearl base with cylindrical flank depth
        val flankSilver = Color(0xFFD5DCE6)
        drawPath(
            path = bodyPath,
            brush = Brush.verticalGradient(
                0.0f to flankSilver,
                0.28f to pearlColor,
                0.52f to Color.White,
                0.76f to pearlColor,
                1.0f to flankSilver,
                startY = py(7.0f),
                endY = py(17.0f)
            )
        )

        val hiBrush = Brush.linearGradient(
            colors = listOf(hiPrimaryColor, hiDeepColor),
            start = Offset(px(25.0f), py(8.0f)),
            end = Offset(px(8.0f), py(16.0f))
        )

        val sumiColor = Color(0xFF131722)

        if (patternVariant == 0) {
            // Variant 0 (Taisho Sanke): Bright pearl base + bold red patches + bold black Sumi spots
            val headPatch = Path().apply {
                moveTo(px(25.6f), py(11.8f))
                cubicTo(px(24.8f), py(8.2f), px(21.4f), py(7.3f + shoulderFlex), px(19.2f), py(8.6f + shoulderFlex))
                cubicTo(px(18.6f), py(10.8f + shoulderFlex), px(20.6f), py(13.2f), px(22.4f), py(13.8f))
                cubicTo(px(24.0f), py(14.2f), px(25.6f), py(13.3f), px(25.6f), py(11.8f))
                close()
            }
            drawPath(path = headPatch, brush = hiBrush)

            val saddlePatch = Path().apply {
                moveTo(px(17.4f), py(7.4f + shoulderFlex))
                cubicTo(px(15.2f), py(7.1f + midFlex), px(12.6f), py(7.7f + midFlex), px(11.1f), py(9.5f + midFlex))
                cubicTo(px(10.6f), py(11.8f + midFlex), px(12.2f), py(14.8f + midFlex), px(14.6f), py(15.2f + midFlex * 0.8f))
                cubicTo(px(16.6f), py(15.0f + shoulderFlex), px(17.6f), py(12.2f + shoulderFlex), px(17.4f), py(7.4f + shoulderFlex))
                close()
            }
            drawPath(path = saddlePatch, brush = hiBrush)

            val tailSpot = Path().apply {
                moveTo(px(9.8f), py(9.8f + peduncleFlex * 0.65f))
                cubicTo(px(8.4f), py(10.3f + peduncleFlex), px(7.2f), py(10.6f + peduncleFlex), px(7.2f), py(13.4f + peduncleFlex))
                cubicTo(px(8.4f), py(13.5f + peduncleFlex), px(9.7f), py(12.8f + peduncleFlex * 0.7f), px(9.8f), py(9.8f + peduncleFlex * 0.65f))
                close()
            }
            drawPath(path = tailSpot, brush = hiBrush)

            // Prominent Sumi black Sanke ink patches
            val sumiShoulder = Path().apply {
                moveTo(px(19.0f), py(12.8f + shoulderFlex))
                cubicTo(px(17.2f), py(12.4f + shoulderFlex), px(15.0f), py(13.4f + midFlex * 0.5f), px(14.6f), py(15.4f + midFlex * 0.4f))
                cubicTo(px(16.2f), py(16.9f + shoulderFlex), px(18.8f), py(16.7f + shoulderFlex), px(19.4f), py(14.6f + shoulderFlex))
                close()
            }
            drawPath(path = sumiShoulder, color = sumiColor)

            val sumiMid = Path().apply {
                moveTo(px(13.6f), py(7.2f + midFlex))
                cubicTo(px(11.6f), py(7.6f + midFlex), px(10.4f), py(9.2f + peduncleFlex * 0.6f), px(11.4f), py(11.4f + midFlex * 0.7f))
                cubicTo(px(12.8f), py(11.6f + midFlex), px(14.0f), py(9.6f + midFlex), px(13.6f), py(7.2f + midFlex))
                close()
            }
            drawPath(path = sumiMid, color = sumiColor)

            drawOval(
                color = sumiColor,
                topLeft = Offset(px(8.6f), py(11.6f + peduncleFlex * 0.7f)),
                size = Size(2.4f * sx, 1.8f * sy)
            )
        } else {
            // Variant 1 (Yamabuki / Hariwake): Luminous golden-amber dorsal patterns on creamy white, no black collar
            val crownBlaze = Path().apply {
                moveTo(px(25.5f), py(12.1f))
                cubicTo(px(24.9f), py(8.8f), px(22.0f), py(7.6f), px(19.6f), py(8.6f + shoulderFlex))
                cubicTo(px(19.2f), py(10.8f + shoulderFlex), px(20.6f), py(13.6f), px(22.8f), py(14.5f))
                cubicTo(px(24.5f), py(14.6f), px(25.5f), py(13.5f), px(25.5f), py(12.1f))
                close()
            }
            drawPath(path = crownBlaze, brush = hiBrush)

            val sweepingGoldSaddle = Path().apply {
                moveTo(px(18.4f), py(9.8f + shoulderFlex))
                cubicTo(px(16.6f), py(7.4f + shoulderFlex), px(13.8f), py(7.6f + midFlex), px(12.2f), py(10.0f + midFlex))
                cubicTo(px(11.6f), py(12.4f + midFlex), px(13.2f), py(15.6f + midFlex * 0.8f), px(15.6f), py(15.8f + shoulderFlex * 0.8f))
                cubicTo(px(17.8f), py(15.6f + shoulderFlex), px(18.8f), py(12.6f + shoulderFlex), px(18.4f), py(9.8f + shoulderFlex))
                close()
            }
            drawPath(path = sweepingGoldSaddle, brush = hiBrush)

            val rearGoldPatch = Path().apply {
                moveTo(px(10.8f), py(9.6f + peduncleFlex * 0.65f))
                cubicTo(px(9.2f), py(10.0f + peduncleFlex), px(7.4f), py(10.5f + peduncleFlex), px(7.3f), py(13.5f + peduncleFlex))
                cubicTo(px(9.0f), py(13.9f + peduncleFlex), px(10.6f), py(12.8f + peduncleFlex * 0.7f), px(10.8f), py(9.6f + peduncleFlex * 0.65f))
                close()
            }
            drawPath(path = rearGoldPatch, brush = hiBrush)
        }

        // Subtle operculum gill curve hints behind cheek
        listOf(-1f, 1f).forEach { dir ->
            val gill = Path().apply {
                moveTo(px(20.6f), py(12f + dir * 2.8f))
                quadraticTo(px(21.1f), py(12f + dir * 3.8f), px(20.1f), py(12f + dir * 4.4f))
            }
            drawPath(
                path = gill,
                color = outlineColor.copy(alpha = 0.24f),
                style = Stroke(width = strokePx * 0.8f, cap = StrokeCap.Round)
            )
        }
    }

    // Crisp dark pond-ink perimeter contour
    drawPath(
        path = bodyPath,
        color = outlineColor.copy(alpha = if (isDarkSurface) 0.45f else 0.36f),
        style = Stroke(width = strokePx, join = StrokeJoin.Round)
    )

    // 6. Dorsal fin spine ridge running gently down top centerline
    val dorsalShadow = Path().apply {
        moveTo(px(16.6f), py(12.2f + shoulderFlex * 0.7f))
        cubicTo(
            px(14.4f), py(12.2f + midFlex * 0.8f),
            px(12.0f), py(12.2f + midFlex),
            px(9.6f), py(12.2f + peduncleFlex * 0.8f)
        )
    }
    val dorsalRidge = Path().apply {
        moveTo(px(16.6f), py(11.9f + shoulderFlex * 0.7f))
        cubicTo(
            px(14.4f), py(11.9f + midFlex * 0.8f),
            px(12.0f), py(11.9f + midFlex),
            px(9.6f), py(11.9f + peduncleFlex * 0.8f)
        )
    }
    drawPath(
        path = dorsalShadow,
        color = outlineColor.copy(alpha = 0.16f),
        style = Stroke(width = (1.15f * s).coerceAtLeast(1.1f), cap = StrokeCap.Round)
    )
    drawPath(
        path = dorsalRidge,
        color = pearlColor.copy(alpha = 0.56f),
        style = Stroke(width = (0.72f * s).coerceAtLeast(0.85f), cap = StrokeCap.Round)
    )

    // 7. Glossy wide-set carp eyes
    val eyeRadius = 1.05f * s
    drawKoiEye(center = Offset(px(22.7f), py(9.45f)), radiusPx = eyeRadius)
    drawKoiEye(center = Offset(px(22.7f), py(14.55f)), radiusPx = eyeRadius)
}

/**
 * Draws a side-profile naturalistic Kohaku/Sanke Koi carp facing +X within
 * [left, top, width, height], complete with arching dorsal back, veil caudal/pectoral/dorsal
 * fins, curved gill operculum, pearl belly shading, Kohaku spots, barbel, and carp eye.
 */
fun DrawScope.drawRealisticSideKoi(
    hiPrimaryColor: Color,
    hiDeepColor: Color,
    width: Float = size.width,
    height: Float = size.height,
    left: Float = 0f,
    top: Float = 0f,
    pearlColor: Color = Color(0xFFFAF6EE),
    outlineColor: Color = Color(0xFF141824),
    isDarkSurface: Boolean = true,
    swimTimeSec: Float = 0f,
    motionWeight: Float = 1f,
    tailSway: Float = 0f
) {
    val sx = width / 28f
    val sy = height / 16f
    val s = minOf(sx, sy)
    fun px(x: Float) = left + x * sx
    fun py(y: Float) = top + y * sy

    val wag = (tailSway * 0.42f).coerceIn(-1.2f, 1.2f)
    val finBeat = sin(swimTimeSec * 9.5f) * 0.7f * motionWeight
    val strokePx = (0.48f * s).coerceAtLeast(0.75f)

    // 1. Translucent arched dorsal fin
    val dorsalFin = Path().apply {
        moveTo(px(16.6f), py(3.8f))
        cubicTo(
            px(15.4f), py(1.3f + wag * 0.12f),
            px(13.2f), py(1.1f + wag * 0.2f),
            px(9.6f), py(4.8f + wag * 0.35f)
        )
        lineTo(px(9.9f), py(5.8f + wag * 0.3f))
        cubicTo(
            px(12.2f), py(4.3f),
            px(14.6f), py(3.8f),
            px(16.6f), py(3.8f)
        )
        close()
    }
    drawKoiFinVeil(
        path = dorsalFin,
        baseColor = hiPrimaryColor.copy(alpha = 0.48f),
        tipColor = pearlColor.copy(alpha = 0.72f),
        outlineColor = outlineColor,
        gradStart = Offset(px(13.5f), py(4.5f)),
        gradEnd = Offset(px(13.5f), py(1.3f)),
        rayLines = listOf(
            Offset(px(15.0f), py(3.7f)) to Offset(px(14.3f), py(1.8f + wag * 0.12f)),
            Offset(px(13.2f), py(4.1f)) to Offset(px(12.3f), py(2.0f + wag * 0.2f)),
            Offset(px(11.4f), py(4.7f)) to Offset(px(10.6f), py(3.3f + wag * 0.3f))
        ),
        strokePx = strokePx * 0.85f
    )

    // 2. Lower pelvic & anal fins underneath curved belly
    val pelvicFin = Path().apply {
        moveTo(px(15.3f), py(11.7f))
        cubicTo(px(14.3f), py(14.0f), px(12.6f), py(14.6f), px(11.7f), py(13.6f))
        lineTo(px(13.4f), py(11.4f))
        close()
    }
    drawPath(path = pelvicFin, color = pearlColor.copy(alpha = 0.68f))
    drawPath(
        path = pelvicFin,
        color = outlineColor.copy(alpha = 0.25f),
        style = Stroke(width = strokePx * 0.8f)
    )

    val analFin = Path().apply {
        moveTo(px(10.9f), py(10.3f + wag * 0.2f))
        cubicTo(px(9.8f), py(12.6f + wag * 0.35f), px(8.4f), py(12.5f + wag * 0.45f), px(8.2f), py(11.2f + wag * 0.4f))
        lineTo(px(9.2f), py(9.7f + wag * 0.3f))
        close()
    }
    drawPath(path = analFin, color = pearlColor.copy(alpha = 0.62f))
    drawPath(
        path = analFin,
        color = outlineColor.copy(alpha = 0.25f),
        style = Stroke(width = strokePx * 0.8f)
    )

    // 3. Flowing bilobed veil caudal (tail) fin
    val tailFin = Path().apply {
        moveTo(px(8.0f), py(6.3f + wag * 0.38f))
        cubicTo(
            px(5.2f), py(3.2f + wag * 0.7f),
            px(2.4f), py(1.6f + wag * 1.15f),
            px(1.3f), py(2.8f + wag * 1.15f)
        )
        cubicTo(
            px(1.9f), py(5.4f + wag * 0.9f),
            px(3.8f), py(7.2f + wag * 0.8f),
            px(4.3f), py(8.1f + wag * 0.75f)
        )
        cubicTo(
            px(3.8f), py(9.0f + wag * 0.8f),
            px(2.0f), py(11.0f + wag * 0.9f),
            px(1.5f), py(13.6f + wag * 1.15f)
        )
        cubicTo(
            px(2.6f), py(14.5f + wag * 1.15f),
            px(5.2f), py(12.4f + wag * 0.7f),
            px(8.0f), py(9.6f + wag * 0.38f)
        )
        close()
    }
    drawKoiFinVeil(
        path = tailFin,
        baseColor = hiPrimaryColor.copy(alpha = 0.85f),
        tipColor = pearlColor.copy(alpha = 0.68f),
        outlineColor = outlineColor,
        gradStart = Offset(px(8.0f), py(8.0f + wag * 0.4f)),
        gradEnd = Offset(px(1.5f), py(8.0f + wag)),
        rayLines = listOf(
            Offset(px(7.4f), py(7.0f + wag * 0.4f)) to Offset(px(2.4f), py(4.0f + wag)),
            Offset(px(7.4f), py(8.0f + wag * 0.4f)) to Offset(px(4.3f), py(8.1f + wag * 0.75f)),
            Offset(px(7.4f), py(8.9f + wag * 0.4f)) to Offset(px(2.6f), py(12.4f + wag))
        ),
        strokePx = strokePx * 0.85f
    )

    // 4. Anatomical side-profile Koi body (arched crown, curved belly, blunt carp snout)
    val bodyPath = Path().apply {
        moveTo(px(26.1f), py(8.2f))
        cubicTo(
            px(25.3f), py(4.5f),
            px(20.6f), py(3.0f),
            px(16.4f), py(3.5f)
        )
        cubicTo(
            px(12.8f), py(4.0f),
            px(9.8f), py(5.3f + wag * 0.25f),
            px(7.8f), py(6.3f + wag * 0.38f)
        )
        lineTo(px(7.8f), py(9.6f + wag * 0.38f))
        cubicTo(
            px(10.5f), py(10.9f + wag * 0.25f),
            px(14.2f), py(12.5f),
            px(18.5f), py(12.2f)
        )
        cubicTo(
            px(22.4f), py(11.9f),
            px(25.3f), py(10.6f),
            px(26.1f), py(8.2f)
        )
        close()
    }

    clipPath(bodyPath) {
        // 3D cylindrical pearl-to-silver belly volume
        drawPath(
            path = bodyPath,
            brush = Brush.verticalGradient(
                0.0f to Color.White,
                0.55f to pearlColor,
                0.85f to Color(0xFFD2DBE6),
                1.0f to Color(0xFFB8C4D4),
                startY = py(3.0f),
                endY = py(12.6f)
            )
        )

        val hiBrush = Brush.linearGradient(
            colors = listOf(hiPrimaryColor, hiDeepColor),
            start = Offset(px(25.0f), py(3.5f)),
            end = Offset(px(8.0f), py(10.5f))
        )

        // Kohaku Hi patch 1: Snout to crown cap
        val headPatch = Path().apply {
            moveTo(px(26.5f), py(7.6f))
            cubicTo(px(25.2f), py(3.4f), px(20.6f), py(2.5f), px(18.6f), py(3.3f))
            cubicTo(px(18.2f), py(5.8f), px(19.6f), py(7.6f), px(21.4f), py(7.9f))
            cubicTo(px(23.5f), py(8.2f), px(25.2f), py(8.2f), px(26.5f), py(7.6f))
            close()
        }
        drawPath(path = headPatch, brush = hiBrush)

        // Kohaku Hi patch 2: Broad mid-dorsal saddle sweeping over shoulder
        val saddlePatch = Path().apply {
            moveTo(px(17.1f), py(3.1f))
            cubicTo(px(14.5f), py(2.9f), px(12.2f), py(3.8f), px(11.2f), py(5.4f + wag * 0.2f))
            cubicTo(px(11.4f), py(8.2f + wag * 0.15f), px(13.4f), py(9.2f), px(15.6f), py(8.6f))
            cubicTo(px(17.1f), py(8.0f), px(17.4f), py(5.4f), px(17.1f), py(3.1f))
            close()
        }
        drawPath(path = saddlePatch, brush = hiBrush)

        // Kohaku Hi patch 3: Tail wrist spot
        val tailPatch = Path().apply {
            moveTo(px(9.8f), py(5.0f + wag * 0.3f))
            cubicTo(px(8.6f), py(5.6f + wag * 0.35f), px(7.6f), py(6.0f + wag * 0.38f), px(7.6f), py(9.0f + wag * 0.38f))
            cubicTo(px(8.7f), py(9.0f + wag * 0.35f), px(9.7f), py(7.8f + wag * 0.3f), px(9.8f), py(5.0f + wag * 0.3f))
            close()
        }
        drawPath(path = tailPatch, brush = hiBrush)

        // Prominent Sumi black ink markings for sharp tricolor contrast
        drawOval(
            color = Color(0xFF131722),
            topLeft = Offset(px(12.6f), py(7.4f)),
            size = Size(2.8f * sx, 1.9f * sy)
        )
        drawOval(
            color = Color(0xFF131722),
            topLeft = Offset(px(8.6f), py(7.1f + wag * 0.25f)),
            size = Size(1.9f * sx, 1.4f * sy)
        )

        // Curved gill operculum line behind cheek
        val gillArc = Path().apply {
            moveTo(px(20.6f), py(5.2f))
            cubicTo(px(19.6f), py(7.2f), px(19.8f), py(9.4f), px(21.1f), py(10.8f))
        }
        drawPath(
            path = gillArc,
            color = outlineColor.copy(alpha = 0.36f),
            style = Stroke(width = strokePx * 0.95f, cap = StrokeCap.Round)
        )

        // Subtle diamond scale arcs across mid-flank
        listOf(16.6f to 8.9f, 15.2f to 9.4f, 17.8f to 9.5f).forEach { (cx, cy) ->
            drawArc(
                color = outlineColor.copy(alpha = 0.14f),
                startAngle = -55f,
                sweepAngle = 110f,
                useCenter = false,
                topLeft = Offset(px(cx), py(cy)),
                size = Size(1.4f * sx, 1.4f * sy),
                style = Stroke(width = (strokePx * 0.65f).coerceAtLeast(0.5f), cap = StrokeCap.Round)
            )
        }

        // Upper dorsal wet sheen highlight
        val sheen = Path().apply {
            moveTo(px(23.5f), py(4.5f))
            cubicTo(px(19.8f), py(3.5f), px(15.6f), py(3.7f), px(12.2f), py(4.6f))
        }
        drawPath(
            path = sheen,
            color = Color.White.copy(alpha = 0.34f),
            style = Stroke(width = (strokePx * 1.3f).coerceAtLeast(1.0f), cap = StrokeCap.Round)
        )
    }

    // Crisp outer carp contour
    drawPath(
        path = bodyPath,
        color = outlineColor.copy(alpha = if (isDarkSurface) 0.48f else 0.38f),
        style = Stroke(width = strokePx, join = StrokeJoin.Round)
    )

    // 5. Foreground fluttering pectoral fin overlapping lower chest/gill
    val pecFin = Path().apply {
        moveTo(px(19.6f), py(10.0f))
        cubicTo(
            px(17.7f), py(10.4f),
            px(15.7f), py(12.3f + finBeat),
            px(16.3f), py(14.3f + finBeat)
        )
        cubicTo(
            px(18.0f), py(14.7f + finBeat),
            px(19.7f), py(12.7f),
            px(20.1f), py(10.8f)
        )
        close()
    }
    drawKoiFinVeil(
        path = pecFin,
        baseColor = pearlColor.copy(alpha = 0.85f),
        tipColor = hiPrimaryColor.copy(alpha = 0.45f),
        outlineColor = outlineColor,
        gradStart = Offset(px(19.6f), py(10.2f)),
        gradEnd = Offset(px(16.4f), py(14.0f + finBeat)),
        rayLines = listOf(
            Offset(px(19.3f), py(10.5f)) to Offset(px(16.8f), py(13.4f + finBeat)),
            Offset(px(19.6f), py(10.7f)) to Offset(px(17.9f), py(13.8f + finBeat))
        ),
        strokePx = strokePx * 0.8f
    )

    // 6. Delicate whisker barbel sweeping gently down and back beside lip
    val barbelColor = if (isDarkSurface) {
        Color(0xFFE7C78C).copy(alpha = 0.72f)
    } else {
        outlineColor.copy(alpha = 0.45f)
    }
    val barbel = Path().apply {
        moveTo(px(25.1f), py(9.8f))
        quadraticTo(px(24.8f), py(11.0f), px(23.6f), py(11.4f))
    }
    drawPath(
        path = barbel,
        color = barbelColor,
        style = Stroke(width = (strokePx * 0.75f).coerceAtLeast(0.65f), cap = StrokeCap.Round)
    )

    // 7. Glossy koi carp eye
    drawKoiEye(center = Offset(px(23.1f), py(6.7f)), radiusPx = 1.22f * s)
}
