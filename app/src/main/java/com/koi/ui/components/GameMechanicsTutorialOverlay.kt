package com.koi.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.koi.ui.R
import com.koi.ui.model.NavigationTab
import com.koi.ui.theme.KoiSpacing
import com.koi.ui.theme.KoiTheme
import com.koi.ui.theme.KoiTypeTokens
import com.koi.ui.theme.PondBlack
import com.koi.ui.theme.rememberPrefersReducedMotion

enum class TutorialTarget {
    POND_HERO_REDESIGN,
    MINI_PLAYER_AND_VINYL,
    SEARCH_VIBE_ENGINE,
    LIBRARY_QUEUE_AND_ARC,
    SETTINGS_APPEARANCE_AND_TIMER
}

data class TutorialMission(
    val stepIndex: Int,
    val target: TutorialTarget,
    val tab: NavigationTab = NavigationTab.HOME,
    val jpAccent: String,
    val questBadge: String,
    val title: String,
    val loreDescription: String,
    val objectivePrompt: String,
    val actionButtonText: String,
    val iconVector: Any // ImageVector or Int drawable resource
)

/**
 * Single source of truth for the Koi v2.0.0 update walkthrough missions.
 */
fun getUpdateTutorialMissions(): List<TutorialMission> = listOf(
    TutorialMission(
        stepIndex = 0,
        target = TutorialTarget.POND_HERO_REDESIGN,
        tab = NavigationTab.HOME,
        jpAccent = "新装 · 鯉二点零",
        questBadge = "KOI 2.0 • 1 OF 5 • REDESIGN",
        title = "Midnight Koi & Pond Redesign",
        loreDescription = "Every screen is rebuilt with Playfair Display headings, Manrope UI typography, custom 2dp vector iconography, offline & error recovery banners, and this illustrated Pond Hero with quick Spatial Studio access.",
        objectivePrompt = "Tap the Pond Hero card above to jump into the player, or tap Spatial Studio.",
        actionButtonText = "Next: Vinyl & Koi",
        iconVector = Icons.Rounded.AutoAwesome
    ),
    TutorialMission(
        stepIndex = 1,
        target = TutorialTarget.MINI_PLAYER_AND_VINYL,
        tab = NavigationTab.HOME,
        jpAccent = "円盤 · 双鯉",
        questBadge = "KOI 2.0 • 2 OF 5 • VINYL & QUEUE",
        title = "Vinyl Record, Dual Koi & Queue",
        loreDescription = "Open the Now Playing sheet for a counter-clockwise gramophone vinyl disc orbited by dual Koi fish, live synced lyrics, and a rebuilt Queue with drag-to-reorder, Smart Shuffle restore, and Undo.",
        objectivePrompt = "Tap or swipe up the Floating Mini-Player below to inspect Vinyl, Queue & Lyrics.",
        actionButtonText = "Next: Vibe Search",
        iconVector = Icons.Rounded.Album
    ),
    TutorialMission(
        stepIndex = 2,
        target = TutorialTarget.SEARCH_VIBE_ENGINE,
        tab = NavigationTab.SEARCH,
        jpAccent = "探索 · 共鳴",
        questBadge = "KOI 2.0 • 3 OF 5 • VIBE ENGINE",
        title = "Clean Search & Similar Vibe Radio",
        loreDescription = "Search now elevates official studio audio over unrequested slowed, 8D, karaoke, or cover uploads. Playing a search result builds a cohesive Similar Vibe queue from Song Radio and Related tracks.",
        objectivePrompt = "Search any track above or pick a Koi mood tile below to launch a matching vibe queue.",
        actionButtonText = "Next: Pro Queue & Arc",
        iconVector = Icons.Rounded.Search
    ),
    TutorialMission(
        stepIndex = 3,
        target = TutorialTarget.LIBRARY_QUEUE_AND_ARC,
        tab = NavigationTab.YOUR_LIBRARY,
        jpAccent = "蔵書 · 円弧",
        questBadge = "KOI 2.0 • 4 OF 5 • LIBRARY & ARC",
        title = "Multi-Select Queue & Polar Disc Arc",
        loreDescription = "Use the checklist button to batch-queue playlists or songs, tap QR to scan or share full-color Koi Pond cards, and open any playlist below for the new Polar Circular Disc Arc view.",
        objectivePrompt = "Try Checklist or QR Scan above, or open any playlist below for the Polar Arc view.",
        actionButtonText = "Next: Themes & Timer",
        iconVector = Icons.AutoMirrored.Rounded.QueueMusic
    ),
    TutorialMission(
        stepIndex = 4,
        target = TutorialTarget.SETTINGS_APPEARANCE_AND_TIMER,
        tab = NavigationTab.SETTINGS,
        jpAccent = "外観 · 砂時計",
        questBadge = "KOI 2.0 • 5 OF 5 • THEMES & DIAL",
        title = "Dual Themes, Accents & 3-Ring Timer",
        loreDescription = "Switch live between Midnight Koi, Sakura Day, and System across 4 Koi color accents. Scroll down to try the new Concentric 3-Ring Rotating Sleep Timer dial and System States monitor.",
        objectivePrompt = "Tap Midnight Koi, Sakura Day, or any Koi accent swatch above to preview live.",
        actionButtonText = "Finish Koi 2.0 Tour",
        iconVector = Icons.Rounded.ColorLens
    )
)

/**
 * Interactive spotlight walkthrough overlay highlighting the major features added in Koi v2.0.0.
 */
@Composable
fun GameMechanicsTutorialOverlay(
    currentStep: Int,
    username: String,
    targetBoundsMap: Map<TutorialTarget, Rect>,
    onNextStep: () -> Unit,
    onComplete: () -> Unit,
    onSkip: () -> Unit,
    onActionClick: (TutorialTarget) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = KoiTheme.colors
    val reducedMotion = rememberPrefersReducedMotion()
    val density = LocalDensity.current
    val configuration = LocalConfiguration.current
    val screenWidthPx = with(density) { configuration.screenWidthDp.dp.toPx() }
    val screenHeightPx = with(density) { configuration.screenHeightDp.dp.toPx() }

    val missions = remember { getUpdateTutorialMissions() }
    val isGraduation = currentStep >= missions.size

    val pulseAlpha: Float = if (reducedMotion) {
        0.92f
    } else {
        val infiniteTransition = rememberInfiniteTransition(label = "spotlightPulse")
        val anim by infiniteTransition.animateFloat(
            initialValue = 0.55f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(800, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "pulseAlpha"
        )
        anim
    }

    val arrowBounce: Float = if (reducedMotion) {
        0f
    } else {
        val infiniteTransition = rememberInfiniteTransition(label = "arrowBounce")
        val anim by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 7f,
            animationSpec = infiniteRepeatable(
                animation = tween(520, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "arrowBounce"
        )
        anim
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer(alpha = 0.99f) // Required for BlendMode.Clear cutout
    ) {
        if (!isGraduation) {
            val mission = missions[currentStep]
            val recordedBounds = targetBoundsMap[mission.target]

            val targetRect = recordedBounds ?: when (mission.target) {
                TutorialTarget.POND_HERO_REDESIGN -> Rect(
                    left = screenWidthPx * 0.05f,
                    top = screenHeightPx * 0.16f,
                    right = screenWidthPx * 0.95f,
                    bottom = screenHeightPx * 0.44f
                )
                TutorialTarget.MINI_PLAYER_AND_VINYL -> Rect(
                    left = screenWidthPx * 0.04f,
                    top = screenHeightPx * 0.78f,
                    right = screenWidthPx * 0.96f,
                    bottom = screenHeightPx * 0.88f
                )
                TutorialTarget.SEARCH_VIBE_ENGINE -> Rect(
                    left = screenWidthPx * 0.05f,
                    top = screenHeightPx * 0.14f,
                    right = screenWidthPx * 0.95f,
                    bottom = screenHeightPx * 0.22f
                )
                TutorialTarget.LIBRARY_QUEUE_AND_ARC -> Rect(
                    left = screenWidthPx * 0.54f,
                    top = screenHeightPx * 0.06f,
                    right = screenWidthPx * 0.96f,
                    bottom = screenHeightPx * 0.14f
                )
                TutorialTarget.SETTINGS_APPEARANCE_AND_TIMER -> Rect(
                    left = screenWidthPx * 0.05f,
                    top = screenHeightPx * 0.17f,
                    right = screenWidthPx * 0.95f,
                    bottom = screenHeightPx * 0.45f
                )
            }

            val paddingPx = with(density) { 8.dp.toPx() }
            val cutoutLeft = (targetRect.left - paddingPx).coerceAtLeast(0f)
            val cutoutTop = (targetRect.top - paddingPx).coerceAtLeast(0f)
            val cutoutRight = (targetRect.right + paddingPx).coerceAtMost(screenWidthPx)
            val cutoutBottom = (targetRect.bottom + paddingPx).coerceAtMost(screenHeightPx)
            val cutoutWidth = (cutoutRight - cutoutLeft).coerceAtLeast(10f)
            val cutoutHeight = (cutoutBottom - cutoutTop).coerceAtLeast(10f)

            // 1. Dark Pond Scrim with Clear Aperture Cutout
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawRect(color = PondBlack.copy(alpha = 0.84f))

                drawRoundRect(
                    color = Color.Transparent,
                    topLeft = Offset(cutoutLeft, cutoutTop),
                    size = Size(cutoutWidth, cutoutHeight),
                    cornerRadius = CornerRadius(24.dp.toPx(), 24.dp.toPx()),
                    blendMode = BlendMode.Clear
                )

                drawRoundRect(
                    color = colors.primary.copy(alpha = pulseAlpha),
                    topLeft = Offset(cutoutLeft, cutoutTop),
                    size = Size(cutoutWidth, cutoutHeight),
                    cornerRadius = CornerRadius(24.dp.toPx(), 24.dp.toPx()),
                    style = Stroke(width = 2.5.dp.toPx())
                )

                drawRoundRect(
                    color = colors.subtleGold.copy(alpha = pulseAlpha * 0.40f),
                    topLeft = Offset(cutoutLeft - 4.dp.toPx(), cutoutTop - 4.dp.toPx()),
                    size = Size(cutoutWidth + 8.dp.toPx(), cutoutHeight + 8.dp.toPx()),
                    cornerRadius = CornerRadius(26.dp.toPx(), 26.dp.toPx()),
                    style = Stroke(width = 1.2.dp.toPx())
                )
            }

            // 2. Click Interceptors outside the cutout (inside cutout remains live and interactive)
            if (cutoutTop > 1f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(with(density) { cutoutTop.toDp() })
                        .align(Alignment.TopCenter)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {}
                )
            }

            val bottomHeightPx = screenHeightPx - cutoutBottom
            if (bottomHeightPx > 1f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(with(density) { bottomHeightPx.toDp() })
                        .align(Alignment.BottomCenter)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {}
                )
            }

            if (cutoutLeft > 1f) {
                Box(
                    modifier = Modifier
                        .width(with(density) { cutoutLeft.toDp() })
                        .height(with(density) { cutoutHeight.toDp() })
                        .offset(x = 0.dp, y = with(density) { cutoutTop.toDp() })
                        .align(Alignment.TopStart)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {}
                )
            }

            val rightWidthPx = screenWidthPx - cutoutRight
            if (rightWidthPx > 1f) {
                Box(
                    modifier = Modifier
                        .width(with(density) { rightWidthPx.toDp() })
                        .height(with(density) { cutoutHeight.toDp() })
                        .offset(
                            x = with(density) { cutoutRight.toDp() },
                            y = with(density) { cutoutTop.toDp() }
                        )
                        .align(Alignment.TopStart)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {}
                )
            }

            // 3. Editorial Quest Card anchored above or below the cutout
            val isCutoutInTopHalf = (cutoutTop + cutoutHeight / 2f) < screenHeightPx * 0.5f
            val targetCenterX = cutoutLeft + cutoutWidth / 2f

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = KoiSpacing.PageMargin)
                    .padding(
                        top = if (isCutoutInTopHalf) with(density) { (cutoutBottom + 12.dp.toPx()).toDp() } else 16.dp,
                        bottom = if (!isCutoutInTopHalf) with(density) { (screenHeightPx - cutoutTop + 12.dp.toPx()).toDp() } else 16.dp
                    ),
                contentAlignment = if (isCutoutInTopHalf) Alignment.TopCenter else Alignment.BottomCenter
            ) {
                GameHudQuestCard(
                    mission = mission,
                    totalMissions = missions.size,
                    targetCenterX = targetCenterX,
                    screenWidthPx = screenWidthPx,
                    arrowBounce = arrowBounce,
                    isPointingUp = isCutoutInTopHalf,
                    onNext = onNextStep,
                    onSkip = onSkip
                )
            }
        } else {
            // 4. Tour Graduation Card
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawRect(color = PondBlack.copy(alpha = 0.88f))
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(KoiSpacing.PageMargin),
                contentAlignment = Alignment.Center
            ) {
                TutorialGraduationCard(
                    username = username,
                    onEnterApp = onComplete
                )
            }
        }
    }
}

@Composable
private fun GameHudQuestCard(
    mission: TutorialMission,
    totalMissions: Int,
    targetCenterX: Float,
    screenWidthPx: Float,
    arrowBounce: Float,
    isPointingUp: Boolean,
    onNext: () -> Unit,
    onSkip: () -> Unit
) {
    val colors = KoiTheme.colors
    val density = LocalDensity.current
    val arrowHorizontalOffset = with(density) {
        val rawX = targetCenterX - 30.dp.toPx()
        rawX.coerceIn(18.dp.toPx(), screenWidthPx - 88.dp.toPx()).toDp()
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        if (isPointingUp) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = arrowHorizontalOffset)
            ) {
                Icon(
                    imageVector = Icons.Rounded.ArrowUpward,
                    contentDescription = "Target above",
                    tint = colors.primary,
                    modifier = Modifier
                        .offset(y = (-arrowBounce).dp)
                        .size(22.dp)
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            color = colors.surfaceContainer,
            border = BorderStroke(1.dp, colors.outline),
            shadowElevation = 12.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp)
            ) {
                // Top Metadata Pill & Skip Link
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(colors.surfaceContainerHigh)
                            .border(1.dp, colors.outline, CircleShape)
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(colors.primary)
                        )
                        Text(
                            text = mission.questBadge,
                            style = KoiTypeTokens.LabelMd,
                            fontWeight = FontWeight.Bold,
                            color = colors.subtleGold
                        )
                    }

                    Text(
                        text = "Skip",
                        style = KoiTypeTokens.LabelMd,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { onSkip() }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Title Row
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(colors.primary.copy(alpha = 0.14f))
                            .border(1.dp, colors.primary.copy(alpha = 0.45f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (mission.iconVector is ImageVector) {
                            Icon(
                                imageVector = mission.iconVector,
                                contentDescription = null,
                                tint = colors.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        } else if (mission.iconVector is Int) {
                            Icon(
                                painter = painterResource(id = mission.iconVector),
                                contentDescription = null,
                                tint = colors.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = mission.jpAccent,
                            style = KoiTypeTokens.JpAccent,
                            color = colors.subtleGold
                        )
                        Text(
                            text = mission.title,
                            style = KoiTypeTokens.HeadlineMd,
                            color = colors.onSurface
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = mission.loreDescription,
                    style = KoiTypeTokens.BodyMd,
                    color = colors.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Interactive Spotlight Hint Card
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.surfaceContainerHigh)
                        .border(1.dp, colors.outline, RoundedCornerShape(16.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = mission.objectivePrompt,
                        style = KoiTypeTokens.LabelMd,
                        color = colors.primary
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Pill Action Button
                Button(
                    onClick = onNext,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.primary,
                        contentColor = colors.onPrimary
                    )
                ) {
                    Text(
                        text = mission.actionButtonText,
                        style = KoiTypeTokens.LabelLg
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Ripple Step Indicator Dots
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    for (i in 0 until totalMissions) {
                        val isActive = i == mission.stepIndex
                        val isPast = i < mission.stepIndex
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 3.dp)
                                .size(if (isActive) 20.dp else 7.dp, 7.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        isActive -> colors.primary
                                        isPast -> colors.subtleGold.copy(alpha = 0.75f)
                                        else -> colors.outline
                                    }
                                )
                        )
                    }
                }
            }
        }

        if (!isPointingUp) {
            Spacer(modifier = Modifier.height(4.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = arrowHorizontalOffset)
            ) {
                Icon(
                    imageVector = Icons.Rounded.ArrowDownward,
                    contentDescription = "Target below",
                    tint = colors.primary,
                    modifier = Modifier
                        .offset(y = arrowBounce.dp)
                        .size(22.dp)
                )
            }
        }
    }
}

@Composable
private fun TutorialGraduationCard(
    username: String,
    onEnterApp: () -> Unit
) {
    val colors = KoiTheme.colors
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(32.dp),
        color = colors.surfaceContainer,
        border = BorderStroke(1.dp, colors.outline),
        shadowElevation = 14.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(68.dp)
                    .clip(CircleShape)
                    .background(colors.primary.copy(alpha = 0.14f))
                    .border(1.dp, colors.primary, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "Tour complete",
                    tint = colors.primary,
                    modifier = Modifier.size(34.dp)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "旅の完了",
                style = KoiTypeTokens.JpAccent,
                color = colors.subtleGold
            )

            Spacer(modifier = Modifier.height(4.dp))

            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(colors.surfaceContainerHigh)
                    .border(1.dp, colors.outline, CircleShape)
                    .padding(horizontal = 12.dp, vertical = 5.dp)
            ) {
                Text(
                    text = "UPDATE TOUR COMPLETE • KOI v2.0.0",
                    style = KoiTypeTokens.LabelMd,
                    fontWeight = FontWeight.Bold,
                    color = colors.subtleGold
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "Welcome to Koi 2.0, $username!",
                style = KoiTypeTokens.HeadlineLg,
                color = colors.onSurface,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "You've toured everything new in v2.0.0: Midnight Koi & Sakura Daylight themes with 4 accents, the rotating Vinyl Player with dual orbiting Koi, Similar Vibe radio & clean search ranking, the Pro Queue & Polar Disc Arc view, and the 3-ring Sleep Timer dial.",
                style = KoiTypeTokens.BodyMd,
                color = colors.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(20.dp))

            SwimmingKoiGlyph(
                color = colors.primary,
                modifier = Modifier.size(width = 32.dp, height = 16.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = onEnterApp,
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 50.dp),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primary,
                    contentColor = colors.onPrimary
                )
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_headphones),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Enter the pond",
                    style = KoiTypeTokens.LabelLg
                )
            }
        }
    }
}
