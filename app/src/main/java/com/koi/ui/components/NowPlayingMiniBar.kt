package com.koi.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.koi.ui.R
import com.koi.ui.model.Track
import com.koi.ui.theme.KoiTheme
import com.koi.ui.theme.KoiTypeTokens
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Stitch Screens 03 & 04 Floating Mini-Player:
 * - Rounded 24.dp editorial card on surfaceContainerHigh with 1.dp outline
 * - 44.dp circular artwork with KoiScalePlaceholder fallback
 * - Calm track title & artist
 * - 48.dp minimum touch targets for Like/Next & circular Primary Play/Pause
 * - 3.dp progress bar along the bottom edge
 * - Supports tap/swipe-up to expand and swipe-left/right/down to dismiss
 */
@Composable
fun NowPlayingMiniBar(
    track: Track,
    isPlaying: Boolean,
    progress: Float,
    onTogglePlayPause: () -> Unit,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
    onSkipNext: (() -> Unit)? = null,
    onToggleLike: (() -> Unit)? = null,
    onDismiss: (() -> Unit)? = null
) {
    val colors = KoiTheme.colors
    val density = LocalDensity.current
    val dismissThresholdPx = with(density) { 88.dp.toPx() }
    val expandThresholdPx = with(density) { 48.dp.toPx() }

    var dragX by remember(track.id) { mutableFloatStateOf(0f) }
    var dragY by remember(track.id) { mutableFloatStateOf(0f) }

    val clampedProgress = progress.coerceIn(0f, 1f)
    val dismissFraction = (maxOf(abs(dragX), dragY.coerceAtLeast(0f)) / (dismissThresholdPx * 1.6f)).coerceIn(0f, 0.7f)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .offset { IntOffset(dragX.roundToInt(), dragY.coerceAtLeast(0f).roundToInt()) }
            .graphicsLayer { alpha = 1f - dismissFraction }
            .pointerInput(track.id, onDismiss) {
                detectDragGestures(
                    onDragEnd = {
                        when {
                            dragY < -expandThresholdPx -> {
                                dragX = 0f
                                dragY = 0f
                                onTap()
                            }
                            onDismiss != null && (abs(dragX) > dismissThresholdPx || dragY > dismissThresholdPx) -> {
                                dragX = 0f
                                dragY = 0f
                                onDismiss()
                            }
                            else -> {
                                dragX = 0f
                                dragY = 0f
                            }
                        }
                    },
                    onDragCancel = {
                        dragX = 0f
                        dragY = 0f
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        if (abs(dragAmount.x) >= abs(dragAmount.y)) {
                            dragX += dragAmount.x
                        } else {
                            dragY += dragAmount.y
                        }
                    }
                )
            },
        shape = RoundedCornerShape(24.dp),
        color = colors.surfaceContainerHigh,
        border = androidx.compose.foundation.BorderStroke(1.dp, colors.outline),
        shadowElevation = 8.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onTap() }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Circular Artwork (44.dp)
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(colors.surfaceContainer)
                        .border(1.dp, colors.outline, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (!track.thumbnailUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = track.thumbnailUrl,
                            contentDescription = track.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        KoiScalePlaceholder(modifier = Modifier.fillMaxSize())
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                // Track Title & Artist
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 4.dp)
                ) {
                    Text(
                        text = track.title,
                        style = KoiTypeTokens.LabelLg,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = track.artist,
                        style = KoiTypeTokens.LabelMd,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Optional Like / Next secondary 48dp button
                if (onToggleLike != null) {
                    IconButton(
                        onClick = onToggleLike,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            painter = painterResource(
                                id = if (track.isLiked) R.drawable.ic_heart_filled else R.drawable.ic_heart
                            ),
                            contentDescription = if (track.isLiked) "Remove favorite" else "Favorite",
                            tint = if (track.isLiked) colors.primary else colors.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                } else if (onSkipNext != null) {
                    IconButton(
                        onClick = onSkipNext,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_skip_next),
                            contentDescription = "Next track",
                            tint = colors.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Dominant Circular Play / Pause Control (48dp touch area, 40dp visual fill)
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .semantics { contentDescription = if (isPlaying) "Pause" else "Play" }
                        .clickable { onTogglePlayPause() },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(colors.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(
                                id = if (isPlaying) R.drawable.ic_pause else R.drawable.ic_play
                            ),
                            contentDescription = null,
                            tint = colors.onPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Hairline Pond Progress Indicator
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .padding(bottom = 6.dp)
                    .height(2.5.dp)
                    .clip(CircleShape)
                    .background(colors.outline.copy(alpha = 0.65f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(clampedProgress)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(colors.primary)
                )
            }
        }
    }
}
