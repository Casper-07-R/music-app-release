package com.koi.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.koi.ui.R
import com.koi.ui.theme.KoiMotion
import com.koi.ui.theme.KoiSpacing
import com.koi.ui.theme.KoiTheme
import com.koi.ui.theme.KoiTypeTokens

/**
 * Screen 02: 4-Step Koi Onboarding ("A quiet pond for your music",
 * "Listen offline, share in person", "Three quiet permissions", "Shape the water around you").
 */
@Composable
fun KoiOnboardingScreen(
    onFinish: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KoiTheme.colors
    val context = LocalContext.current
    var currentStep by remember { mutableIntStateOf(0) }
    val jpLabels = remember { listOf("一 · 鯉", "二 · 響", "三 · 許", "四 · 音") }

    var hasNotificationPerm by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        )
    }
    var hasCameraPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }

    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPerm = granted
    }
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPerm = granted
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.surface)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = KoiSpacing.PageMargin, vertical = 16.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Top Bar: Step JP Counter + Always-Visible Skip
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = jpLabels[currentStep],
                style = KoiTypeTokens.JpAccent,
                color = colors.subtleGold
            )
            Box(
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .clip(CircleShape)
                    .clickable { onFinish() }
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Skip",
                    style = KoiTypeTokens.LabelLg,
                    color = colors.onSurfaceVariant
                )
            }
        }

        // Step Content Container
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(vertical = 16.dp),
            verticalArrangement = Arrangement.Center
        ) {
            when (currentStep) {
                0 -> {
                    // Step 1: Welcome
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp)
                            .aspectRatio(1.45f)
                            .clip(RoundedCornerShape(32.dp))
                            .background(colors.surfaceContainer)
                            .border(1.dp, colors.outline, RoundedCornerShape(32.dp))
                    ) {
                        Image(
                            painter = painterResource(
                                id = if (colors.isDark) R.drawable.pond_hero_night else R.drawable.pond_hero_day
                            ),
                            contentDescription = "Koi swimming beneath a quiet night pond",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Spacer(modifier = Modifier.height(24.dp))
                    Text(
                        text = "A quiet pond for your music",
                        style = KoiTypeTokens.DisplayLgMobile,
                        color = colors.onSurface
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "No feeds, no clutter, no accounts. Just your tracks, playlists, and calm water.",
                        style = KoiTypeTokens.BodyLg,
                        color = colors.onSurfaceVariant
                    )
                }

                1 -> {
                    // Step 2: Music Experience & Offline QR Sharing
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 240.dp)
                            .clip(RoundedCornerShape(32.dp))
                            .background(colors.surfaceContainer)
                            .border(1.dp, colors.outline, RoundedCornerShape(32.dp))
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(128.dp)
                                .border(1.dp, colors.primary.copy(alpha = 0.40f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(80.dp)
                                    .clip(CircleShape)
                                    .background(colors.surfaceContainerHigh)
                                    .border(1.dp, colors.outline, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.koi_empty_state),
                                    contentDescription = "Koi pond vinyl",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                        Text(
                            text = "Offline QR sharing · Up to 500 tracks",
                            style = KoiTypeTokens.LabelMd,
                            color = colors.primary
                        )
                    }
                    Spacer(modifier = Modifier.height(24.dp))
                    Text(
                        text = "Listen offline, share in person",
                        style = KoiTypeTokens.DisplayLgMobile,
                        color = colors.onSurface
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Stream from YouTube Music, download favorites, and share entire playlists across devices with full-color Koi Pond QR cards.",
                        style = KoiTypeTokens.BodyLg,
                        color = colors.onSurfaceVariant
                    )
                }

                2 -> {
                    // Step 3: Three quiet permissions
                    Text(
                        text = "Three quiet permissions",
                        style = KoiTypeTokens.HeadlineLg,
                        color = colors.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "You can change any of these later in Settings.",
                        style = KoiTypeTokens.BodyMd,
                        color = colors.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(20.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        OnboardingPermissionCard(
                            title = "Notifications",
                            body = "Shows playback controls on your lock screen and notification shade.",
                            iconTint = colors.primary,
                            statusLabel = if (hasNotificationPerm) "Allowed" else "Allow",
                            isGranted = hasNotificationPerm,
                            onClick = {
                                if (!hasNotificationPerm && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            },
                            iconContent = {
                                Icon(
                                    imageVector = Icons.Rounded.Notifications,
                                    contentDescription = null,
                                    tint = colors.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        )
                        OnboardingPermissionCard(
                            title = "Audio & Media",
                            body = "Lets Koi play background audio and save offline downloads.",
                            iconTint = colors.aquaticTeal,
                            statusLabel = "Ready",
                            isGranted = true,
                            onClick = {},
                            iconContent = {
                                Icon(
                                    imageVector = Icons.Rounded.GraphicEq,
                                    contentDescription = null,
                                    tint = colors.aquaticTeal,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        )
                        OnboardingPermissionCard(
                            title = "Camera",
                            body = "Used only when you open the QR scanner to import a playlist.",
                            iconTint = colors.subtleGold,
                            statusLabel = if (hasCameraPerm) "Allowed" else "Allow",
                            isGranted = hasCameraPerm,
                            onClick = {
                                if (!hasCameraPerm) {
                                    cameraLauncher.launch(Manifest.permission.CAMERA)
                                }
                            },
                            iconContent = {
                                Icon(
                                    imageVector = Icons.Rounded.QrCodeScanner,
                                    contentDescription = null,
                                    tint = colors.subtleGold,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        )
                    }
                }

                else -> {
                    // Step 4: Audio Intro
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 240.dp)
                            .clip(RoundedCornerShape(32.dp))
                            .background(colors.surfaceContainer)
                            .border(1.dp, colors.outline, RoundedCornerShape(32.dp))
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(144.dp)
                                .border(1.dp, colors.aquaticTeal.copy(alpha = 0.40f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(96.dp)
                                    .border(1.dp, colors.aquaticTeal.copy(alpha = 0.65f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "8D · 16D",
                                    style = KoiTypeTokens.LabelLg,
                                    color = colors.aquaticTeal
                                )
                            }
                        }
                        Text(
                            text = "10-Band Equalizer & Spatial Audio Engine",
                            style = KoiTypeTokens.LabelMd,
                            color = colors.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.height(24.dp))
                    Text(
                        text = "Shape the water around you",
                        style = KoiTypeTokens.DisplayLgMobile,
                        color = colors.onSurface
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Sculpt frequencies with a 10-band equalizer or orbit sound gently in 8D and 16D spatial modes.",
                        style = KoiTypeTokens.BodyLg,
                        color = colors.onSurfaceVariant
                    )
                }
            }
        }

        // Bottom Controls: Ripple-shaped dots + Continue / Enter the pond button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (i in 0..3) {
                    val isSelected = i == currentStep
                    Box(
                        modifier = Modifier
                            .animateContentSize(
                                animationSpec = tween(
                                    durationMillis = KoiMotion.RIPPLE_TOUCH_MS,
                                    easing = KoiMotion.EaseOutCubic
                                )
                            )
                            .width(if (isSelected) 28.dp else 12.dp)
                            .height(12.dp)
                            .clip(CircleShape)
                            .then(
                                if (isSelected) {
                                    Modifier.background(colors.primary)
                                } else {
                                    Modifier.border(1.dp, colors.outline, CircleShape)
                                }
                            )
                            .clickable { currentStep = i }
                    )
                }
            }

            Button(
                onClick = {
                    if (currentStep < 3) {
                        currentStep += 1
                    } else {
                        onFinish()
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primary,
                    contentColor = colors.onPrimary
                ),
                shape = CircleShape,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp)
            ) {
                Text(
                    text = if (currentStep == 3) "Enter the pond" else "Continue",
                    style = KoiTypeTokens.LabelLg
                )
            }
        }
    }
}

@Composable
private fun OnboardingPermissionCard(
    title: String,
    body: String,
    iconTint: androidx.compose.ui.graphics.Color,
    statusLabel: String,
    isGranted: Boolean,
    onClick: () -> Unit,
    iconContent: @Composable () -> Unit
) {
    val colors = KoiTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(colors.surfaceContainer)
            .border(1.dp, colors.outline, RoundedCornerShape(24.dp))
            .clickable(enabled = !isGranted) { onClick() }
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(colors.surfaceContainerHigh),
            contentAlignment = Alignment.Center
        ) {
            iconContent()
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = KoiTypeTokens.TitleMd,
                color = colors.onSurface
            )
            Text(
                text = body,
                style = KoiTypeTokens.BodyMd,
                color = colors.onSurfaceVariant
            )
        }
        Text(
            text = statusLabel,
            style = KoiTypeTokens.LabelMd,
            fontWeight = FontWeight.Bold,
            color = if (isGranted) colors.success else iconTint
        )
    }
}
