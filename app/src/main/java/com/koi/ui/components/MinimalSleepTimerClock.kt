package com.koi.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.koi.ui.theme.*
import kotlin.math.*

private enum class MinimalDialZone {
    OUTER_SECONDS,
    INNER_MINUTES,
    CENTER_HOURS
}

/**
 * Koi Lotus Glass concentric rotatable dial clock: deep jewel cerulean glass face with
 * subtle cyan/pink ambient sheen, color-coded outer (SEC) and inner (MIN) 0..55 rings,
 * central HRS readout, and a 3-o'clock Lotus Cyan-to-Pink selection capsule.
 */
@Composable
fun MinimalSleepTimerClock(
    outerSecondsDialDeg: Float,
    innerMinutesDialDeg: Float,
    centerHoursDialDeg: Float,
    displayHours: Int,
    displayMinutes: Int,
    displaySeconds: Int,
    isRunning: Boolean,
    progressFraction: Float = 0f,
    onRotateSecondsDelta: (Float) -> Unit,
    onRotateMinutesDelta: (Float) -> Unit,
    onRotateHoursDelta: (Float) -> Unit,
    onDialDragStart: () -> Unit,
    onDialDragEnd: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val textMeasurer = rememberTextMeasurer()

    val outerNumeralStyle = remember {
        TextStyle(
            fontFamily = CircularFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 13.5.sp,
            color = RogTextPrimary
        )
    }
    val innerNumeralStyle = remember {
        TextStyle(
            fontFamily = CircularFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 11.5.sp,
            color = RogTextSecondary.copy(alpha = 0.95f)
        )
    }
    val activeMinuteStyle = remember(isRunning) {
        TextStyle(
            fontFamily = CircularFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
            color = if (isRunning) LotusCyanBright else RogTextPrimary
        )
    }
    val activeSecondStyle = remember(isRunning) {
        TextStyle(
            fontFamily = CircularFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 15.5.sp,
            color = if (isRunning) LotusPinkBright else RogTextPrimary
        )
    }
    val centerHourStyle = remember {
        TextStyle(
            fontFamily = CircularFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 40.sp,
            color = RogTextPrimary
        )
    }
    val hrsHintStyle = remember {
        TextStyle(
            fontFamily = CircularFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 8.sp,
            letterSpacing = 1.sp,
            color = RogTextGold.copy(alpha = 0.85f)
        )
    }
    val minHintStyle = remember {
        TextStyle(
            fontFamily = CircularFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 8.sp,
            letterSpacing = 1.sp,
            color = LotusCyanBright.copy(alpha = 0.78f)
        )
    }
    val secHintStyle = remember {
        TextStyle(
            fontFamily = CircularFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 8.sp,
            letterSpacing = 1.sp,
            color = LotusPinkBright.copy(alpha = 0.78f)
        )
    }

    val outerLabels = remember(textMeasurer, outerNumeralStyle) {
        (0 until 60 step 5).associateWith { v -> textMeasurer.measure(v.toString(), style = outerNumeralStyle) }
    }
    val innerLabels = remember(textMeasurer, innerNumeralStyle) {
        (0 until 60 step 5).associateWith { v -> textMeasurer.measure(v.toString(), style = innerNumeralStyle) }
    }
    val minuteCapsuleLabels = remember(textMeasurer, activeMinuteStyle) {
        (0..59).associateWith { v -> textMeasurer.measure(v.toString(), style = activeMinuteStyle) }
    }
    val secondCapsuleLabels = remember(textMeasurer, activeSecondStyle) {
        (0..59).associateWith { v -> textMeasurer.measure(String.format("%02d", v), style = activeSecondStyle) }
    }
    val centerHourLabels = remember(textMeasurer, centerHourStyle) {
        (0..23).associateWith { h -> textMeasurer.measure(h.toString(), style = centerHourStyle) }
    }
    val hrsHint = remember(textMeasurer, hrsHintStyle) { textMeasurer.measure("HRS", hrsHintStyle) }
    val minHint = remember(textMeasurer, minHintStyle) { textMeasurer.measure("MIN", minHintStyle) }
    val secHint = remember(textMeasurer, secHintStyle) { textMeasurer.measure("SEC", secHintStyle) }

    val currentOnSecDelta by rememberUpdatedState(onRotateSecondsDelta)
    val currentOnMinDelta by rememberUpdatedState(onRotateMinutesDelta)
    val currentOnHrDelta by rememberUpdatedState(onRotateHoursDelta)
    val currentOnDragStart by rememberUpdatedState(onDialDragStart)
    val currentOnDragEnd by rememberUpdatedState(onDialDragEnd)
    val currentDisplayedSec by rememberUpdatedState(displaySeconds)
    val currentDisplayedMin by rememberUpdatedState(displayMinutes)
    val currentDisplayedHr by rememberUpdatedState(displayHours)

    var lastHapticMark by remember { mutableIntStateOf(-1) }
    var activeZone by remember { mutableStateOf<MinimalDialZone?>(null) }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()

                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val maxR = minOf(size.width, size.height) / 2f
                    val dx0 = down.position.x - cx
                    val dy0 = down.position.y - cy
                    val rNorm = hypot(dx0, dy0) / maxR

                    val zone = when {
                        rNorm >= 0.67f -> MinimalDialZone.OUTER_SECONDS
                        rNorm >= 0.34f -> MinimalDialZone.INNER_MINUTES
                        else -> MinimalDialZone.CENTER_HOURS
                    }
                    activeZone = zone
                    lastHapticMark = when (zone) {
                        MinimalDialZone.OUTER_SECONDS -> currentDisplayedSec
                        MinimalDialZone.INNER_MINUTES -> currentDisplayedMin
                        MinimalDialZone.CENTER_HOURS -> currentDisplayedHr
                    }
                    currentOnDragStart()

                    var prevAngle = atan2(dy0, dx0) * (180f / PI.toFloat())
                    val isCenterVerticalMode = zone == MinimalDialZone.CENTER_HOURS && rNorm < 0.14f

                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull()
                            if (change == null || !change.pressed) {
                                change?.consume()
                                break
                            }
                            change.consume()

                            if (isCenterVerticalMode) {
                                val deltaY = change.positionChange().y
                                val deltaHours = -deltaY / (maxR * 0.14f)
                                if (abs(deltaHours) > 1e-4f) {
                                    currentOnHrDelta(deltaHours)
                                }
                            } else {
                                val dx = change.position.x - cx
                                val dy = change.position.y - cy
                                val dist = hypot(dx, dy)
                                if (dist > maxR * 0.04f) {
                                    val currAngle = atan2(dy, dx) * (180f / PI.toFloat())
                                    val deltaDeg = SleepTimerDialMath.shortestAngleDeltaDeg(prevAngle, currAngle)
                                    prevAngle = currAngle

                                    when (zone) {
                                        MinimalDialZone.OUTER_SECONDS -> currentOnSecDelta(-deltaDeg / 6f)
                                        MinimalDialZone.INNER_MINUTES -> currentOnMinDelta(-deltaDeg / 6f)
                                        MinimalDialZone.CENTER_HOURS -> currentOnHrDelta(-deltaDeg / 15f)
                                    }
                                }
                            }

                            val currMark = when (zone) {
                                MinimalDialZone.OUTER_SECONDS -> currentDisplayedSec
                                MinimalDialZone.INNER_MINUTES -> currentDisplayedMin
                                MinimalDialZone.CENTER_HOURS -> currentDisplayedHr
                            }
                            if (currMark != lastHapticMark) {
                                lastHapticMark = currMark
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        }
                    } finally {
                        activeZone = null
                        currentOnDragEnd()
                    }
                }
            }
    ) {
        val radius = size.minDimension / 2f
        val center = Offset(size.width / 2f, size.height / 2f)

        // Deep Jewel Cerulean Glass Dial Face (matching Koi's Vinyl Disc & App Backdrop)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFF0A2840),
                    Color(0xFF061B2E),
                    Color(0xFF04101B)
                ),
                center = center,
                radius = radius
            ),
            radius = radius,
            center = center
        )

        // Soft opposing Lotus Cyan & Sakura Pink ambient sheen cones
        drawArc(
            brush = Brush.radialGradient(
                colors = listOf(LotusCyanPrimary.copy(alpha = 0.16f), Color.Transparent),
                center = center,
                radius = radius
            ),
            startAngle = 195f,
            sweepAngle = 70f,
            useCenter = true
        )
        drawArc(
            brush = Brush.radialGradient(
                colors = listOf(LotusPink.copy(alpha = 0.13f), Color.Transparent),
                center = center,
                radius = radius
            ),
            startAngle = 25f,
            sweepAngle = 65f,
            useCenter = true
        )

        // Delicate Lotus glass outer rim
        drawCircle(
            brush = LotusNavBorderBrush,
            radius = radius - 1.dp.toPx(),
            center = center,
            style = Stroke(width = 1.dp.toPx())
        )

        // Live countdown arc along outer perimeter when running
        if (isRunning && progressFraction > 0f) {
            val arcMargin = 3.dp.toPx()
            drawArc(
                brush = LotusAccentGradient,
                startAngle = -90f,
                sweepAngle = 360f * progressFraction.coerceIn(0f, 1f),
                useCenter = false,
                topLeft = Offset(center.x - radius + arcMargin, center.y - radius + arcMargin),
                size = Size((radius - arcMargin) * 2f, (radius - arcMargin) * 2f),
                style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        // Translucent track bands separating Outer (SEC), Inner (MIN), and Center (HRS)
        drawRingGuide(
            center = center,
            guideRadius = 0.785f * radius,
            activeColor = LotusCyanPrimary,
            isActive = activeZone == MinimalDialZone.OUTER_SECONDS
        )
        drawRingGuide(
            center = center,
            guideRadius = 0.50f * radius,
            activeColor = LotusPink,
            isActive = activeZone == MinimalDialZone.INNER_MINUTES
        )

        // Center Cerulean Glass Medallion & 24-tick Hours Crown
        drawCenterMedallionAndTicks(
            center = center,
            medallionRadius = 0.31f * radius,
            tickRadius = 0.285f * radius,
            centerHoursDialDeg = centerHoursDialDeg,
            isHighlighted = activeZone == MinimalDialZone.CENTER_HOURS,
            isRunning = isRunning
        )

        // Outer Dial: 60 Ticks & Numerals (Seconds)
        drawMinimalDialRing(
            center = center,
            tickOuterR = 0.935f * radius,
            majorTickLen = 0.066f * radius,
            minorTickLen = 0.035f * radius,
            numeralR = 0.768f * radius,
            dialAngleDeg = outerSecondsDialDeg,
            labels = outerLabels,
            capsuleClearanceDeg = 10.5f,
            majorTickColor = if (isRunning) LotusCyanBright else RogTextPrimary,
            minorTickColor = RogTextSecondary
        )

        // Inner Dial: 60 Ticks & Numerals (Minutes)
        drawMinimalDialRing(
            center = center,
            tickOuterR = 0.625f * radius,
            majorTickLen = 0.056f * radius,
            minorTickLen = 0.030f * radius,
            numeralR = 0.482f * radius,
            dialAngleDeg = innerMinutesDialDeg,
            labels = innerLabels,
            capsuleClearanceDeg = 14.5f,
            majorTickColor = LotusPinkBright.copy(alpha = 0.92f),
            minorTickColor = RogTextSecondary
        )

        // Center Bold Hours Numeral + HRS label
        val hourLayout = centerHourLabels[displayHours.coerceIn(0, 23)]!!
        drawText(
            textLayoutResult = hourLayout,
            topLeft = Offset(
                center.x - hourLayout.size.width / 2f,
                center.y - hourLayout.size.height / 2f - radius * 0.025f
            )
        )
        drawText(
            textLayoutResult = hrsHint,
            topLeft = Offset(
                center.x - hrsHint.size.width / 2f,
                center.y + hourLayout.size.height * 0.36f
            )
        )

        // 3-o'clock Lotus Cyan-to-Pink Selection Capsule & Circular Lens
        drawLotusThreeOClockCapsule(
            center = center,
            radius = radius,
            minuteLayout = minuteCapsuleLabels[displayMinutes.coerceIn(0, 59)]!!,
            secondLayout = secondCapsuleLabels[displaySeconds.coerceIn(0, 59)]!!,
            minHint = minHint,
            secHint = secHint,
            isRunning = isRunning
        )
    }
}

private fun DrawScope.drawRingGuide(
    center: Offset,
    guideRadius: Float,
    activeColor: Color,
    isActive: Boolean
) {
    drawCircle(
        color = if (isActive) activeColor.copy(alpha = 0.28f) else LotusCyanPrimary.copy(alpha = 0.06f),
        radius = guideRadius,
        center = center,
        style = Stroke(width = if (isActive) 1.6.dp.toPx() else 0.8.dp.toPx())
    )
}

private fun DrawScope.drawCenterMedallionAndTicks(
    center: Offset,
    medallionRadius: Float,
    tickRadius: Float,
    centerHoursDialDeg: Float,
    isHighlighted: Boolean,
    isRunning: Boolean
) {
    drawCircle(
        color = Color(0xA8051727),
        radius = medallionRadius,
        center = center
    )
    drawCircle(
        brush = if (isHighlighted || isRunning) LotusCyanPinkBrush else Brush.linearGradient(
            listOf(LotusCardBorder, LotusPinkBorder)
        ),
        radius = medallionRadius,
        center = center,
        style = Stroke(width = if (isHighlighted) 1.6.dp.toPx() else 0.9.dp.toPx())
    )

    for (h in 0 until 24) {
        val deg = centerHoursDialDeg + h * 15f
        val rad = deg * (PI / 180.0)
        val isMajor = h % 6 == 0
        val innerR = tickRadius - (if (isMajor) 4.dp.toPx() else 2.2.dp.toPx())
        val baseAlpha = if (isHighlighted) 0.85f else 0.35f
        val tickColor = if (isMajor) LotusCyanBright else RogTextSecondary
        drawLine(
            color = tickColor.copy(alpha = if (isMajor) baseAlpha else baseAlpha * 0.7f),
            start = Offset(
                center.x + (innerR * cos(rad)).toFloat(),
                center.y + (innerR * sin(rad)).toFloat()
            ),
            end = Offset(
                center.x + (tickRadius * cos(rad)).toFloat(),
                center.y + (tickRadius * sin(rad)).toFloat()
            ),
            strokeWidth = if (isMajor) 1.3.dp.toPx() else 0.8.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawMinimalDialRing(
    center: Offset,
    tickOuterR: Float,
    majorTickLen: Float,
    minorTickLen: Float,
    numeralR: Float,
    dialAngleDeg: Float,
    labels: Map<Int, TextLayoutResult>,
    capsuleClearanceDeg: Float,
    majorTickColor: Color,
    minorTickColor: Color
) {
    for (i in 0 until 60) {
        val worldDeg = dialAngleDeg + i * 6f
        val rad = worldDeg * (PI / 180.0)
        val isMajor = i % 5 == 0
        val tickInner = tickOuterR - (if (isMajor) majorTickLen else minorTickLen)

        val distFromThree = abs(SleepTimerDialMath.shortestAngleDeltaDeg(worldDeg, 0f))
        val dimFactor = if (distFromThree < capsuleClearanceDeg * 0.65f) 0.16f else 1f
        val color = if (isMajor) {
            majorTickColor.copy(alpha = 0.92f * dimFactor)
        } else {
            minorTickColor.copy(alpha = 0.44f * dimFactor)
        }

        drawLine(
            color = color,
            start = Offset(
                center.x + (tickInner * cos(rad)).toFloat(),
                center.y + (tickInner * sin(rad)).toFloat()
            ),
            end = Offset(
                center.x + (tickOuterR * cos(rad)).toFloat(),
                center.y + (tickOuterR * sin(rad)).toFloat()
            ),
            strokeWidth = if (isMajor) 1.5.dp.toPx() else 0.9.dp.toPx(),
            cap = StrokeCap.Round
        )
    }

    for ((value, layout) in labels) {
        val worldDeg = dialAngleDeg + value * 6f
        val distFromThree = abs(SleepTimerDialMath.shortestAngleDeltaDeg(worldDeg, 0f))
        val fadeAlpha = ((distFromThree - capsuleClearanceDeg) / 9f).coerceIn(0f, 1f)
        if (fadeAlpha <= 0.02f) continue

        val rad = worldDeg * (PI / 180.0)
        val lx = center.x + (numeralR * cos(rad)).toFloat() - layout.size.width / 2f
        val ly = center.y + (numeralR * sin(rad)).toFloat() - layout.size.height / 2f

        drawText(
            textLayoutResult = layout,
            topLeft = Offset(lx, ly),
            alpha = fadeAlpha
        )
    }
}

private fun DrawScope.drawLotusThreeOClockCapsule(
    center: Offset,
    radius: Float,
    minuteLayout: TextLayoutResult,
    secondLayout: TextLayoutResult,
    minHint: TextLayoutResult,
    secHint: TextLayoutResult,
    isRunning: Boolean
) {
    val innerLoupeCenter = Offset(center.x + 0.482f * radius, center.y)
    val outerReadoutCenter = Offset(center.x + 0.768f * radius, center.y)
    val pillHalfH = 0.114f * radius
    val pillLeft = innerLoupeCenter.x - pillHalfH
    val pillRight = center.x + 0.955f * radius
    val pillTop = center.y - pillHalfH
    val pillW = pillRight - pillLeft
    val pillH = pillHalfH * 2f

    // Frosted deep cerulean lens backing
    drawRoundRect(
        color = Color(0xF0051624),
        topLeft = Offset(pillLeft, pillTop),
        size = Size(pillW, pillH),
        cornerRadius = CornerRadius(pillHalfH, pillHalfH)
    )

    // Subtle Lotus Cyan -> Pink inner wash inside the selection capsule
    drawRoundRect(
        brush = Brush.horizontalGradient(
            colors = listOf(
                LotusCyanPrimary.copy(alpha = if (isRunning) 0.18f else 0.10f),
                LotusPink.copy(alpha = if (isRunning) 0.16f else 0.08f)
            ),
            startX = pillLeft,
            endX = pillRight
        ),
        topLeft = Offset(pillLeft, pillTop),
        size = Size(pillW, pillH),
        cornerRadius = CornerRadius(pillHalfH, pillHalfH)
    )

    // Lotus Cyan -> Sakura Pink capsule outline
    val capsuleStrokeBrush = if (isRunning) {
        Brush.horizontalGradient(
            colors = listOf(LotusCyanBright, LotusPinkBright),
            startX = pillLeft,
            endX = pillRight
        )
    } else {
        Brush.horizontalGradient(
            colors = listOf(LotusCyanPrimary.copy(alpha = 0.85f), LotusPink.copy(alpha = 0.85f)),
            startX = pillLeft,
            endX = pillRight
        )
    }
    drawRoundRect(
        brush = capsuleStrokeBrush,
        topLeft = Offset(pillLeft, pillTop),
        size = Size(pillW, pillH),
        cornerRadius = CornerRadius(pillHalfH, pillHalfH),
        style = Stroke(width = if (isRunning) 1.7.dp.toPx() else 1.3.dp.toPx())
    )

    // Circular MIN loop at left end of capsule
    drawCircle(
        color = if (isRunning) LotusCyanBright else LotusCyanPrimary.copy(alpha = 0.9f),
        radius = pillHalfH,
        center = innerLoupeCenter,
        style = Stroke(width = if (isRunning) 1.7.dp.toPx() else 1.3.dp.toPx())
    )

    // Crisp 3-o'clock marker tick
    drawLine(
        color = if (isRunning) LotusPinkBright else LotusPink.copy(alpha = 0.85f),
        start = Offset(pillRight - 0.068f * radius, center.y),
        end = Offset(pillRight - 0.018f * radius, center.y),
        strokeWidth = 1.6.dp.toPx(),
        cap = StrokeCap.Round
    )

    // Active Minute & Second readings
    drawText(
        textLayoutResult = minuteLayout,
        topLeft = Offset(
            innerLoupeCenter.x - minuteLayout.size.width / 2f,
            innerLoupeCenter.y - minuteLayout.size.height / 2f
        )
    )
    drawText(
        textLayoutResult = secondLayout,
        topLeft = Offset(
            outerReadoutCenter.x - secondLayout.size.width / 2f,
            outerReadoutCenter.y - secondLayout.size.height / 2f
        )
    )

    // Unit micro-labels cleanly below capsule
    val hintTop = pillTop + pillH + 3.dp.toPx()
    drawText(
        textLayoutResult = minHint,
        topLeft = Offset(innerLoupeCenter.x - minHint.size.width / 2f, hintTop)
    )
    drawText(
        textLayoutResult = secHint,
        topLeft = Offset(outerReadoutCenter.x - secHint.size.width / 2f, hintTop)
    )
}
