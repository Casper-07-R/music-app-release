package com.koi.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.koi.ui.R
import com.koi.ui.theme.KoiSpacing
import com.koi.ui.theme.KoiTheme
import com.koi.ui.theme.KoiTypeTokens

private val KoiJpAccentStyle = KoiTypeTokens.JpAccent

/**
 * Screen 16: Calm Offline Banner ("You are offline" -> "Downloads").
 */
@Composable
fun KoiOfflineBanner(
    onDownloadsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KoiTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(colors.surfaceContainer)
            .border(1.dp, colors.outline, RoundedCornerShape(24.dp))
            .padding(16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = "You are offline",
                style = KoiTypeTokens.TitleMd,
                color = colors.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "Downloaded tracks remain playable.",
                style = KoiTypeTokens.BodyMd,
                color = colors.onSurfaceVariant
            )
        }
        Box(
            modifier = Modifier
                .defaultMinSize(minHeight = 40.dp)
                .clip(CircleShape)
                .background(colors.surfaceContainerHigh)
                .border(1.dp, colors.outline, CircleShape)
                .clickable { onDownloadsClick() }
                .padding(horizontal = 16.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Downloads",
                style = KoiTypeTokens.LabelMd,
                color = colors.onSurface
            )
        }
    }
}

/**
 * Screen 16: Calm Playback Error Banner ("Playback paused" -> "Retry").
 */
@Composable
fun KoiPlaybackErrorBanner(
    message: String = "Stream interrupted. Tap to retry.",
    onRetryClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KoiTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(colors.surfaceContainer)
            .border(1.dp, colors.error.copy(alpha = 0.60f), RoundedCornerShape(24.dp))
            .padding(16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = "Playback paused",
                style = KoiTypeTokens.TitleMd,
                color = colors.error
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = message,
                style = KoiTypeTokens.BodyMd,
                color = colors.onSurfaceVariant
            )
        }
        Box(
            modifier = Modifier
                .defaultMinSize(minHeight = 40.dp)
                .clip(CircleShape)
                .background(colors.primary)
                .clickable { onRetryClick() }
                .padding(horizontal = 16.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Retry",
                style = KoiTypeTokens.LabelMd,
                color = colors.onPrimary
            )
        }
    }
}

/**
 * Screen 16: Editorial Confirmation Dialog (e.g., "Clear listening queue?").
 */
@Composable
fun KoiConfirmationDialog(
    title: String,
    body: String,
    keepLabel: String = "Keep",
    confirmLabel: String,
    isDestructive: Boolean = false,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val colors = KoiTheme.colors
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(32.dp),
            color = colors.surfaceContainerHigh,
            border = BorderStroke(1.dp, colors.outline),
            tonalElevation = 0.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = title,
                    style = KoiTypeTokens.HeadlineMd,
                    color = colors.onSurface
                )
                Text(
                    text = body,
                    style = KoiTypeTokens.BodyMd,
                    color = colors.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text(
                            text = keepLabel,
                            style = KoiTypeTokens.LabelLg,
                            color = colors.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = onConfirm,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isDestructive) colors.secondary else colors.primary,
                            contentColor = if (isDestructive) colors.onSecondary else colors.onPrimary
                        ),
                        shape = CircleShape,
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)
                    ) {
                        Text(
                            text = confirmLabel,
                            style = KoiTypeTokens.LabelLg
                        )
                    }
                }
            }
        }
    }
}

/**
 * Screen 16: Pill Snackbar ("Added to Night Lanterns" -> "Undo").
 */
@Composable
fun KoiPillSnackbar(
    message: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KoiTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(colors.surfaceContainerHigh)
            .border(1.dp, colors.outline, CircleShape)
            .clickable { onDismiss() }
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = message,
            style = KoiTypeTokens.BodyMd,
            color = colors.onSurface,
            modifier = Modifier.weight(1f)
        )
        if (!actionLabel.isNullOrBlank() && onAction != null) {
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = actionLabel,
                style = KoiTypeTokens.LabelMd,
                fontWeight = FontWeight.Bold,
                color = colors.primary,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable {
                        onAction()
                        onDismiss()
                    }
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }
}

/**
 * Screen 16: Full System States & Motion reference screen accessible from Settings.
 */
@Composable
fun KoiSystemStatesScreen(
    onBackClick: () -> Unit,
    onOpenDownloads: () -> Unit,
    onRetryPlayback: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KoiTheme.colors
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.surface)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = KoiSpacing.PageMargin, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(colors.surfaceContainer)
                    .border(1.dp, colors.outline, CircleShape)
                    .clickable { onBackClick() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_arrow_back),
                    contentDescription = "Back",
                    tint = colors.onSurface,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "状態 · 動き",
                    style = KoiJpAccentStyle,
                    color = colors.subtleGold
                )
                Text(
                    text = "System States & Motion",
                    style = KoiTypeTokens.HeadlineLg,
                    color = colors.onSurface
                )
                Text(
                    text = "250-450ms ease-out-cubic · Respects reduce-motion",
                    style = KoiTypeTokens.BodyMd,
                    color = colors.onSurfaceVariant
                )
            }
        }

        // Koi Loader & Missing Art
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(24.dp))
                    .background(colors.surfaceContainer)
                    .border(1.dp, colors.outline, RoundedCornerShape(24.dp))
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                KoiSwimmingLoader(size = 64.dp, color = colors.primary)
                Text(
                    text = "Koi loader",
                    style = KoiTypeTokens.LabelMd,
                    color = colors.onSurface
                )
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(24.dp))
                    .background(colors.surfaceContainer)
                    .border(1.dp, colors.outline, RoundedCornerShape(24.dp))
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                KoiScalePlaceholder(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .border(1.dp, colors.outline, CircleShape)
                )
                Text(
                    text = "Missing art",
                    style = KoiTypeTokens.LabelMd,
                    color = colors.onSurface
                )
            }
        }

        KoiOfflineBanner(onDownloadsClick = onOpenDownloads)
        KoiPlaybackErrorBanner(onRetryClick = onRetryPlayback)

        // Motion & Compose Specs card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(colors.surfaceContainer)
                .border(1.dp, colors.outline, RoundedCornerShape(24.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "Motion & Compose Specs",
                style = KoiTypeTokens.TitleMd,
                color = colors.onSurface
            )
            Text(
                text = "Touch ripple: 280ms · Arc focus spring: 350ms · Mini-player shared-element: 420ms ease-out-cubic",
                style = KoiTypeTokens.LabelMd,
                color = colors.onSurfaceVariant
            )
        }
    }
}
