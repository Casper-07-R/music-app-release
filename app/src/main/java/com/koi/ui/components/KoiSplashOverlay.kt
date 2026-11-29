package com.koi.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.koi.ui.R
import com.koi.ui.theme.DeepIndigo
import com.koi.ui.theme.KoiMotion
import com.koi.ui.theme.KoiOrange
import com.koi.ui.theme.KoiSpacing
import com.koi.ui.theme.KoiTypeTokens
import com.koi.ui.theme.MidnightOnSurface
import com.koi.ui.theme.MidnightOnSurfaceVariant
import com.koi.ui.theme.MidnightOutline
import com.koi.ui.theme.PondBlack
import com.koi.ui.theme.SubtleGold
import com.koi.ui.theme.rememberPrefersReducedMotion

/**
 * Screen 01: Splash — Midnight Koi
 * Deep pond black & indigo gradient, concentric animated ripples, and official Koi app icon.
 */
@Composable
fun KoiSplashOverlay(
    modifier: Modifier = Modifier
) {
    val reducedMotion = rememberPrefersReducedMotion()

    val ripple1Scale: Float
    val ripple1Alpha: Float
    val ripple2Scale: Float
    val ripple2Alpha: Float

    if (reducedMotion) {
        ripple1Scale = 1f
        ripple1Alpha = 0.45f
        ripple2Scale = 1f
        ripple2Alpha = 0.30f
    } else {
        val infiniteTransition = rememberInfiniteTransition(label = "splashRipple")
        val p1 by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3600, easing = KoiMotion.EaseOutCubic),
                repeatMode = RepeatMode.Restart
            ),
            label = "ripple1"
        )
        val p2 = (p1 + 0.5f) % 1f
        ripple1Scale = 0.85f + 0.60f * p1
        ripple1Alpha = 0.45f * (1f - p1)
        ripple2Scale = 0.85f + 0.60f * p2
        ripple2Alpha = 0.35f * (1f - p2)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        DeepIndigo.copy(alpha = 0.60f),
                        PondBlack,
                        PondBlack
                    )
                )
            )
            .background(PondBlack.copy(alpha = 0.35f))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = KoiSpacing.PageMargin, vertical = 20.dp)
    ) {
        // Top subtle JP accent matching Screen 01
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "夜池",
                style = KoiTypeTokens.JpAccent,
                color = SubtleGold
            )
        }

        // Center Pond + App Icon + Display Title
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            Box(
                modifier = Modifier.size(224.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(192.dp)
                        .scale(ripple1Scale)
                        .alpha(ripple1Alpha)
                        .border(1.dp, MidnightOutline, CircleShape)
                )
                Box(
                    modifier = Modifier
                        .size(160.dp)
                        .scale(ripple2Scale)
                        .alpha(ripple2Alpha)
                        .border(1.dp, KoiOrange.copy(alpha = 0.50f), CircleShape)
                )
                Box(
                    modifier = Modifier
                        .size(160.dp)
                        .clip(CircleShape)
                        .background(DeepIndigo)
                        .border(1.dp, MidnightOutline, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_launcher_round),
                        contentDescription = stringResource(id = R.string.app_name),
                        modifier = Modifier
                            .fillMaxSize()
                            .scale(512f / 482f)
                            .clip(CircleShape),
                        contentScale = ContentScale.Crop
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Koi",
                    style = KoiTypeTokens.DisplayLgMobile,
                    color = MidnightOnSurface
                )
                Text(
                    text = "鯉",
                    style = KoiTypeTokens.JpAccent,
                    color = SubtleGold
                )
            }
        }

        // Bottom Editorial Caption & Gesture Indicator
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Quiet listening beside the water",
                style = KoiTypeTokens.LabelMd,
                color = MidnightOnSurfaceVariant
            )
        }
    }
}
