package com.koi.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.koi.ui.theme.*
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Koi Lotus-styled concentric-dial modal dialog for setting and monitoring the sleep timer.
 */
@Composable
fun SleepTimerSheet(
    remainingSeconds: Int,
    totalTimerSeconds: Int = 0,
    lastConfiguredSeconds: Int = 30 * 60,
    onSetTimerSeconds: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()

    val isRunning = remainingSeconds > 0
    val initialSeconds = remember {
        if (remainingSeconds > 0) remainingSeconds
        else lastConfiguredSeconds.coerceIn(60, SleepTimerDialMath.MAX_TIMER_SECONDS)
    }

    var pendingTotalSeconds by remember { mutableIntStateOf(initialSeconds) }
    var isUserDragging by remember { mutableStateOf(false) }
    var isPresetAnimating by remember { mutableStateOf(false) }

    val (initH, initM, initS) = remember(initialSeconds) {
        SleepTimerDialMath.decomposeDuration(initialSeconds)
    }

    val outerDegAnim = remember { Animatable(-initS * 6f) }
    val innerDegAnim = remember { Animatable(-initM * 6f) }
    val centerDegAnim = remember { Animatable(-initH * 15f) }

    // Continuous finger-drag accumulators
    var dragTotalSecFloat by remember { mutableFloatStateOf(initialSeconds.toFloat()) }
    var dragTotalMinFloat by remember { mutableFloatStateOf((initialSeconds / 60).toFloat()) }
    var dragFixedSecMod by remember { mutableIntStateOf(initialSeconds % 60) }
    var dragHourFloat by remember { mutableFloatStateOf((initialSeconds / 3600).toFloat()) }
    var dragFixedSubHourSec by remember { mutableIntStateOf(initialSeconds % 3600) }
    var lastDragIntTotal by remember { mutableIntStateOf(initialSeconds) }

    var lastTickRemaining by remember { mutableIntStateOf(remainingSeconds) }
    var lastTickTimeMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(remainingSeconds) {
        if (remainingSeconds > 0) {
            val prev = lastTickRemaining
            lastTickRemaining = remainingSeconds
            lastTickTimeMs = System.currentTimeMillis()
            if (!isUserDragging && !isPresetAnimating) {
                pendingTotalSeconds = remainingSeconds
                val (h, m, s) = SleepTimerDialMath.decomposeDuration(remainingSeconds)

                if (prev > 0 && prev - remainingSeconds == 1) {
                    val (ph, pm, _) = SleepTimerDialMath.decomposeDuration(prev)
                    if (m != pm) {
                        launch {
                            val target = innerDegAnim.value +
                                SleepTimerDialMath.shortestAngleDeltaDeg(innerDegAnim.value, -m * 6f)
                            innerDegAnim.animateTo(target, tween(240, easing = FastOutSlowInEasing))
                        }
                    }
                    if (h != ph) {
                        launch {
                            val target = centerDegAnim.value +
                                SleepTimerDialMath.shortestAngleDeltaDeg(centerDegAnim.value, -h * 15f)
                            centerDegAnim.animateTo(target, tween(300, easing = FastOutSlowInEasing))
                        }
                    }
                } else if (prev != remainingSeconds) {
                    launch {
                        val target = outerDegAnim.value +
                            SleepTimerDialMath.shortestAngleDeltaDeg(outerDegAnim.value, -s * 6f)
                        outerDegAnim.animateTo(target, tween(280, easing = FastOutSlowInEasing))
                    }
                    launch {
                        val target = innerDegAnim.value +
                            SleepTimerDialMath.shortestAngleDeltaDeg(innerDegAnim.value, -m * 6f)
                        innerDegAnim.animateTo(target, tween(320, easing = FastOutSlowInEasing))
                    }
                    launch {
                        val target = centerDegAnim.value +
                            SleepTimerDialMath.shortestAngleDeltaDeg(centerDegAnim.value, -h * 15f)
                        centerDegAnim.animateTo(target, tween(360, easing = FastOutSlowInEasing))
                    }
                }
            }
        } else {
            val prev = lastTickRemaining
            lastTickRemaining = 0
            if (prev == 1 && !isUserDragging && !isPresetAnimating) {
                pendingTotalSeconds = 0
                launch {
                    val tOut = outerDegAnim.value +
                        SleepTimerDialMath.shortestAngleDeltaDeg(outerDegAnim.value, 0f)
                    outerDegAnim.animateTo(tOut, tween(180, easing = FastOutSlowInEasing))
                }
                launch {
                    val tIn = innerDegAnim.value +
                        SleepTimerDialMath.shortestAngleDeltaDeg(innerDegAnim.value, 0f)
                    innerDegAnim.animateTo(tIn, tween(220, easing = FastOutSlowInEasing))
                }
                launch {
                    val tCtr = centerDegAnim.value +
                        SleepTimerDialMath.shortestAngleDeltaDeg(centerDegAnim.value, 0f)
                    centerDegAnim.animateTo(tCtr, tween(260, easing = FastOutSlowInEasing))
                }
            }
        }
    }

    // Smooth continuous sweep on the outer seconds dial while timer is active
    LaunchedEffect(isRunning, isUserDragging, isPresetAnimating) {
        if (!isRunning || isUserDragging || isPresetAnimating) return@LaunchedEffect

        var lastSmoothSec = remainingSeconds.toFloat()
        while (true) {
            withFrameMillis { }
            val elapsedSinceTick = ((System.currentTimeMillis() - lastTickTimeMs).coerceIn(0L, 999L)) / 1000f
            val smoothSec = (remainingSeconds - elapsedSinceTick).coerceAtLeast(0f)
            val delta = smoothSec - lastSmoothSec
            if (delta in -1.5f..0.2f) {
                outerDegAnim.snapTo(outerDegAnim.value - delta * 6f)
            }
            lastSmoothSec = smoothSec
        }
    }

    val activeTotalSeconds = if (isRunning && !isUserDragging && !isPresetAnimating) {
        remainingSeconds
    } else {
        pendingTotalSeconds
    }
    val (dispH, dispM, dispS) = SleepTimerDialMath.decomposeDuration(activeTotalSeconds)
    val progressFraction = if (isRunning && totalTimerSeconds > 0) {
        (remainingSeconds.toFloat() / totalTimerSeconds.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    fun animateToSeconds(targetSeconds: Int, applyIfRunning: Boolean) {
        val clamped = targetSeconds.coerceIn(0, SleepTimerDialMath.MAX_TIMER_SECONDS)
        val (th, tm, ts) = SleepTimerDialMath.decomposeDuration(clamped)
        pendingTotalSeconds = clamped
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)

        coroutineScope.launch {
            isPresetAnimating = true
            try {
                coroutineScope {
                    launch {
                        val tOut = outerDegAnim.value +
                            SleepTimerDialMath.shortestAngleDeltaDeg(outerDegAnim.value, -ts * 6f)
                        outerDegAnim.animateTo(tOut, tween(340, easing = FastOutSlowInEasing))
                    }
                    launch {
                        val tIn = innerDegAnim.value +
                            SleepTimerDialMath.shortestAngleDeltaDeg(innerDegAnim.value, -tm * 6f)
                        innerDegAnim.animateTo(tIn, tween(380, easing = FastOutSlowInEasing))
                    }
                    launch {
                        val tCtr = centerDegAnim.value +
                            SleepTimerDialMath.shortestAngleDeltaDeg(centerDegAnim.value, -th * 15f)
                        centerDegAnim.animateTo(tCtr, tween(420, easing = FastOutSlowInEasing))
                    }
                }
            } finally {
                isPresetAnimating = false
            }
        }

        if (applyIfRunning && isRunning) {
            onSetTimerSeconds(clamped)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(RogObsidian.copy(alpha = 0.78f))
                .clickable(onClick = onDismiss),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 20.dp)
                    .widthIn(max = 420.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { /* Consume taps inside dialog card */ },
                shape = RoundedCornerShape(30.dp),
                color = Color(0xF0071D30),
                border = BorderStroke(1.1.dp, LotusNavBorderBrush),
                tonalElevation = 14.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xFF0A273E),
                                    Color(0xFF061B2D),
                                    Color(0xFF0B1631)
                                )
                            )
                        )
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Header matching Koi's Lotus Glass sheets
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isRunning) {
                                            Brush.linearGradient(
                                                listOf(
                                                    LotusCyanPrimary.copy(alpha = 0.28f),
                                                    LotusPink.copy(alpha = 0.24f)
                                                )
                                            )
                                        } else {
                                            Brush.linearGradient(listOf(LotusGlassRow, LotusGlassRow))
                                        }
                                    )
                                    .border(
                                        0.9.dp,
                                        if (isRunning) LotusCyanPinkBrush else SolidColor(LotusCardBorder),
                                        CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Bedtime,
                                    contentDescription = "Sleep Timer",
                                    tint = if (isRunning) LotusCyanBright else RogTextGold,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "SLEEP TIMER",
                                        fontSize = 11.5.sp,
                                        fontFamily = CircularFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.1.sp,
                                        color = RogTextGold
                                    )
                                    if (isRunning) {
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(LotusPink.copy(alpha = 0.22f))
                                                .border(0.7.dp, LotusPinkBorder, RoundedCornerShape(6.dp))
                                                .padding(horizontal = 6.dp, vertical = 1.dp)
                                        ) {
                                            Text(
                                                text = "LIVE",
                                                fontSize = 9.sp,
                                                fontFamily = CircularFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                color = LotusPinkBright
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = if (isRunning) {
                                        "Fading in ${SleepTimerDialMath.formatDuration(remainingSeconds)}"
                                    } else {
                                        "Rotate rings • fades out in final 60s"
                                    },
                                    fontSize = 12.5.sp,
                                    fontFamily = CircularFontFamily,
                                    color = RogTextSecondary
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(LotusGlassRow)
                                .border(0.8.dp, LotusCardBorder, CircleShape)
                                .clickable { onDismiss() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close Sleep Timer",
                                tint = RogTextSecondary,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Koi Lotus Concentric Rotatable Dial Clock
                    MinimalSleepTimerClock(
                        outerSecondsDialDeg = outerDegAnim.value,
                        innerMinutesDialDeg = innerDegAnim.value,
                        centerHoursDialDeg = centerDegAnim.value,
                        displayHours = dispH,
                        displayMinutes = dispM,
                        displaySeconds = dispS,
                        isRunning = isRunning && !isUserDragging,
                        progressFraction = progressFraction,
                        onDialDragStart = {
                            isUserDragging = true
                            val base = if (isRunning) remainingSeconds else pendingTotalSeconds
                            lastDragIntTotal = base
                            dragTotalSecFloat = base.toFloat()
                            dragTotalMinFloat = (base / 60).toFloat()
                            dragFixedSecMod = base % 60
                            dragHourFloat = (base / 3600).toFloat()
                            dragFixedSubHourSec = base % 3600
                        },
                        onRotateSecondsDelta = { deltaSec ->
                            val next = (dragTotalSecFloat + deltaSec)
                                .coerceIn(0f, SleepTimerDialMath.MAX_TIMER_SECONDS.toFloat())
                            val actualDelta = next - dragTotalSecFloat
                            dragTotalSecFloat = next

                            val newInt = next.roundToInt().coerceIn(0, SleepTimerDialMath.MAX_TIMER_SECONDS)
                            val prevMin = lastDragIntTotal / 60
                            val newMin = newInt / 60
                            val prevHr = lastDragIntTotal / 3600
                            val newHr = newInt / 3600

                            lastDragIntTotal = newInt
                            pendingTotalSeconds = newInt

                            coroutineScope.launch {
                                outerDegAnim.snapTo(outerDegAnim.value - actualDelta * 6f)
                            }
                            if (newMin != prevMin) {
                                val (_, mVal, _) = SleepTimerDialMath.decomposeDuration(newInt)
                                coroutineScope.launch {
                                    val tIn = innerDegAnim.value +
                                        SleepTimerDialMath.shortestAngleDeltaDeg(innerDegAnim.value, -mVal * 6f)
                                    innerDegAnim.animateTo(tIn, tween(140, easing = FastOutSlowInEasing))
                                }
                            }
                            if (newHr != prevHr) {
                                val (hVal, _, _) = SleepTimerDialMath.decomposeDuration(newInt)
                                coroutineScope.launch {
                                    val tCtr = centerDegAnim.value +
                                        SleepTimerDialMath.shortestAngleDeltaDeg(centerDegAnim.value, -hVal * 15f)
                                    centerDegAnim.animateTo(tCtr, tween(180, easing = FastOutSlowInEasing))
                                }
                            }
                        },
                        onRotateMinutesDelta = { deltaMin ->
                            val maxMin = ((SleepTimerDialMath.MAX_TIMER_SECONDS - dragFixedSecMod) / 60).toFloat()
                            val nextMin = (dragTotalMinFloat + deltaMin).coerceIn(0f, maxMin)
                            val actualDeltaMin = nextMin - dragTotalMinFloat
                            dragTotalMinFloat = nextMin

                            val newInt = (nextMin.roundToInt() * 60 + dragFixedSecMod)
                                .coerceIn(0, SleepTimerDialMath.MAX_TIMER_SECONDS)
                            val prevHr = lastDragIntTotal / 3600
                            val newHr = newInt / 3600

                            lastDragIntTotal = newInt
                            pendingTotalSeconds = newInt

                            coroutineScope.launch {
                                innerDegAnim.snapTo(innerDegAnim.value - actualDeltaMin * 6f)
                            }
                            if (newHr != prevHr) {
                                val (hVal, _, _) = SleepTimerDialMath.decomposeDuration(newInt)
                                coroutineScope.launch {
                                    val tCtr = centerDegAnim.value +
                                        SleepTimerDialMath.shortestAngleDeltaDeg(centerDegAnim.value, -hVal * 15f)
                                    centerDegAnim.animateTo(tCtr, tween(180, easing = FastOutSlowInEasing))
                                }
                            }
                        },
                        onRotateHoursDelta = { deltaHr ->
                            val nextHr = (dragHourFloat + deltaHr).coerceIn(0f, 23f)
                            val actualDeltaHr = nextHr - dragHourFloat
                            dragHourFloat = nextHr

                            val newInt = (nextHr.roundToInt() * 3600 + dragFixedSubHourSec)
                                .coerceIn(0, SleepTimerDialMath.MAX_TIMER_SECONDS)
                            lastDragIntTotal = newInt
                            pendingTotalSeconds = newInt

                            coroutineScope.launch {
                                centerDegAnim.snapTo(centerDegAnim.value - actualDeltaHr * 15f)
                            }
                        },
                        onDialDragEnd = {
                            isUserDragging = false
                            val (h, m, s) = SleepTimerDialMath.decomposeDuration(pendingTotalSeconds)
                            coroutineScope.launch {
                                launch {
                                    val tOut = outerDegAnim.value +
                                        SleepTimerDialMath.shortestAngleDeltaDeg(outerDegAnim.value, -s * 6f)
                                    outerDegAnim.animateTo(tOut, tween(150, easing = FastOutSlowInEasing))
                                }
                                launch {
                                    val tIn = innerDegAnim.value +
                                        SleepTimerDialMath.shortestAngleDeltaDeg(innerDegAnim.value, -m * 6f)
                                    innerDegAnim.animateTo(tIn, tween(150, easing = FastOutSlowInEasing))
                                }
                                launch {
                                    val tCtr = centerDegAnim.value +
                                        SleepTimerDialMath.shortestAngleDeltaDeg(centerDegAnim.value, -h * 15f)
                                    centerDegAnim.animateTo(tCtr, tween(170, easing = FastOutSlowInEasing))
                                }
                            }
                            if (isRunning) {
                                onSetTimerSeconds(pendingTotalSeconds)
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 328.dp)
                            .clip(CircleShape)
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // Segmented Preset Bar (matching HomeScreen Spatial Switcher & KoiBottomNavBar)
                    val presets = listOf(
                        15 * 60 to "15m",
                        30 * 60 to "30m",
                        45 * 60 to "45m",
                        60 * 60 to "1h",
                        90 * 60 to "1.5h"
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(RogSurfaceMedium.copy(alpha = 0.55f))
                            .border(0.8.dp, LotusCardBorder, RoundedCornerShape(12.dp))
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        presets.forEach { (secs, label) ->
                            val isSelected = activeTotalSeconds == secs
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(9.dp))
                                    .then(
                                        if (isSelected) {
                                            Modifier
                                                .background(
                                                    Brush.horizontalGradient(
                                                        listOf(
                                                            LotusCyanPrimary.copy(alpha = 0.30f),
                                                            LotusPink.copy(alpha = 0.25f)
                                                        )
                                                    )
                                                )
                                                .border(0.8.dp, LotusCyanPinkBrush, RoundedCornerShape(9.dp))
                                        } else {
                                            Modifier.background(Color.Transparent)
                                        }
                                    )
                                    .clickable {
                                        animateToSeconds(secs, applyIfRunning = true)
                                    }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 12.sp,
                                    fontFamily = CircularFontFamily,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) LotusCyanBright else RogTextSecondary,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Action Buttons matching Koi's LotusButtonGradient CTA & Glass Secondary Button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (isRunning) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(LotusPink.copy(alpha = 0.14f))
                                    .border(1.dp, LotusPinkBorder, RoundedCornerShape(14.dp))
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onSetTimerSeconds(0)
                                        animateToSeconds(0, applyIfRunning = false)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Turn Off",
                                    fontFamily = CircularFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.5.sp,
                                    color = LotusPinkBright
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1.25f)
                                    .height(46.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(LotusButtonGradient)
                                    .border(1.dp, LotusPinkBorder, RoundedCornerShape(14.dp))
                                    .clickable { onDismiss() },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Done",
                                    fontFamily = CircularFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = RogObsidian
                                )
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .weight(0.9f)
                                    .height(46.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(LotusGlassRow)
                                    .border(0.9.dp, LotusCardBorder, RoundedCornerShape(14.dp))
                                    .clickable {
                                        animateToSeconds(0, applyIfRunning = false)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Reset",
                                    fontFamily = CircularFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.5.sp,
                                    color = RogTextSecondary
                                )
                            }

                            val canStart = pendingTotalSeconds > 0
                            Box(
                                modifier = Modifier
                                    .weight(1.5f)
                                    .height(46.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .then(
                                        if (canStart) {
                                            Modifier
                                                .background(LotusButtonGradient)
                                                .border(1.dp, LotusPinkBorder, RoundedCornerShape(14.dp))
                                        } else {
                                            Modifier
                                                .background(RogSurfaceSubtle)
                                                .border(0.9.dp, LotusCardBorder, RoundedCornerShape(14.dp))
                                        }
                                    )
                                    .clickable(enabled = canStart) {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onSetTimerSeconds(pendingTotalSeconds)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Start Timer",
                                    fontFamily = CircularFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = if (canStart) RogObsidian else RogTextMuted
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
