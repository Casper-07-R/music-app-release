package com.koi.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.koi.backend.audio.AudioDspConfig
import com.koi.backend.audio.AudioProfile
import com.koi.backend.audio.SpatialMode
import com.koi.backend.innertube.StreamQuality
import com.koi.backend.player.BatteryOptimizationHelper
import com.koi.backend.update.GitHubAsset
import com.koi.backend.update.GitHubRelease
import com.koi.backend.update.UpdateUiState
import com.koi.ui.R
import com.koi.ui.components.KoiConfirmationDialog
import com.koi.ui.components.KoiSwimmingLoader
import com.koi.ui.components.TutorialTarget
import com.koi.ui.theme.KoiAccent
import com.koi.ui.theme.KoiSpacing
import com.koi.ui.theme.KoiTheme
import com.koi.ui.theme.KoiThemeMode
import com.koi.ui.theme.KoiTypeTokens
import com.koi.ui.theme.tabularNums
import com.koi.ui.viewmodel.UsageMetrics
import java.io.File

/**
 * Stitch Screen 15: Settings & Preferences
 * - "設定" Japanese accent + Playfair Display "Settings"
 * - Appearance: Theme Mode (Midnight Koi | Sakura Day | System) + 4 Koi Accent Swatches
 * - Audio & Playback: Spatial Mode, Equalizer, Profile Selector, Streaming Quality, Sleep Timer
 * - Profile, Onboarding Walkthrough, System States showcase, Downloads, Clear Cache confirmation, Battery opt, App Updates
 */
@Composable
fun SettingsScreen(
    updateState: UpdateUiState,
    dspConfig: AudioDspConfig,
    usageMetrics: UsageMetrics,
    sleepTimerRemainingSeconds: Int,
    onBackClick: () -> Unit,
    onSelectSpatialMode: (SpatialMode) -> Unit,
    onToggleMasterDsp: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenSurroundStudio: () -> Unit,
    onOpenProfileSelector: () -> Unit,
    onResetProfile: (AudioProfile) -> Unit = {},
    onSetSleepTimer: (Int) -> Unit,
    onOpenSleepTimer: () -> Unit = {},
    streamingQuality: StreamQuality = StreamQuality.AUTO,
    onOpenStreamingQualitySheet: () -> Unit = {},
    onClearCacheClick: () -> Unit,
    onCheckForUpdate: () -> Unit,
    onPreviewUpdate: () -> Unit = {},
    onReplayTutorial: () -> Unit = {},
    onDownloadUpdate: (GitHubRelease, GitHubAsset) -> Unit,
    onCancelDownload: () -> Unit,
    onInstallUpdate: (File) -> Unit,
    username: String = "Listener",
    themeMode: KoiThemeMode = KoiThemeMode.MIDNIGHT_KOI,
    koiAccent: KoiAccent = KoiAccent.KOHAKU_ORANGE,
    onSelectThemeMode: (KoiThemeMode) -> Unit = {},
    onSelectKoiAccent: (KoiAccent) -> Unit = {},
    onOpenProfile: () -> Unit = {},
    onOpenDownloads: () -> Unit = {},
    onOpenFourStepOnboarding: () -> Unit = {},
    onOpenSystemStates: () -> Unit = {},
    onTargetPositioned: (TutorialTarget, Rect) -> Unit = { _, _ -> },
    showBackButton: Boolean = false,
    modifier: Modifier = Modifier
) {
    val colors = KoiTheme.colors
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var showClearCacheDialog by remember { mutableStateOf(false) }

    var isIgnoringBatteryOpt by remember {
        mutableStateOf(BatteryOptimizationHelper.isIgnoringBatteryOptimizations(context))
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isIgnoringBatteryOpt = BatteryOptimizationHelper.isIgnoringBatteryOptimizations(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(colors.surface)
            .statusBarsPadding(),
        contentPadding = PaddingValues(
            start = KoiSpacing.PageMargin,
            end = KoiSpacing.PageMargin,
            top = 14.dp,
            bottom = 176.dp
        ),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (showBackButton) {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(colors.surfaceContainer)
                            .border(1.dp, colors.outline, CircleShape)
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_arrow_back),
                            contentDescription = "Back",
                            tint = colors.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "設定",
                        style = KoiTypeTokens.JpAccent,
                        color = colors.subtleGold
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Settings",
                        style = KoiTypeTokens.DisplayLgMobile,
                        color = colors.onSurface
                    )
                }
            }
        }

        // 1. Appearance (Dual-Theme & Accent Picker — Screen 15 Core)
        item {
            SettingsCardSection(
                jp = "外観",
                title = "Appearance",
                cardModifier = Modifier.onGloballyPositioned { coords ->
                    onTargetPositioned(TutorialTarget.SETTINGS_APPEARANCE_AND_TIMER, coords.boundsInRoot())
                }
            ) {
                Text(
                    text = "Pond atmosphere",
                    style = KoiTypeTokens.LabelLg,
                    color = colors.onSurface
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CircleShape)
                        .background(colors.surface)
                        .border(1.dp, colors.outline, CircleShape)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    KoiThemeMode.values().forEach { mode ->
                        val selected = themeMode == mode
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 42.dp)
                                .clip(CircleShape)
                                .background(if (selected) colors.primary else Color.Transparent)
                                .clickable { onSelectThemeMode(mode) }
                                .padding(horizontal = 8.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = mode.label,
                                style = KoiTypeTokens.LabelMd,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) colors.onPrimary else colors.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "Accent · ${koiAccent.label}",
                    style = KoiTypeTokens.LabelLg,
                    color = colors.onSurface
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    KoiAccent.values().forEach { accent ->
                        val selected = accent == koiAccent
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .border(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) colors.onSurface else colors.outline,
                                    shape = CircleShape
                                )
                                .clickable { onSelectKoiAccent(accent) }
                                .padding(6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                                    .background(accent.swatchColor)
                            )
                        }
                    }
                }
            }
        }

        // 2. Audio & Playback
        item {
            SettingsCardSection(jp = "音響", title = "Audio & Playback") {
                SettingsToggleRow(
                    title = "Master DSP engine",
                    subtitle = if (dspConfig.masterEnabled) "Equalizer & spatial cues active" else "Bypassed for clean direct output",
                    checked = dspConfig.masterEnabled,
                    onCheckedChange = { onToggleMasterDsp() }
                )

                HairlineSpacer()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        SpatialMode.OFF to "Stereo",
                        SpatialMode.MODE_8D to "8D",
                        SpatialMode.MODE_16D to "16D Dual"
                    ).forEach { (mode, label) ->
                        val selected = dspConfig.spatialMode == mode
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 40.dp)
                                .clip(CircleShape)
                                .background(if (selected) colors.success else colors.surfaceContainerHigh)
                                .border(1.dp, if (selected) colors.success else colors.outline, CircleShape)
                                .clickable { onSelectSpatialMode(mode) }
                                .padding(vertical = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = KoiTypeTokens.LabelMd,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) colors.onSuccess else colors.onSurfaceVariant
                            )
                        }
                    }
                }

                HairlineSpacer()

                SettingsActionRow(
                    title = "10-Band Equalizer",
                    subtitle = if (dspConfig.eqEnabled) "Preset: ${dspConfig.eqPreset}" else "Flat · Tap to sculpt bands",
                    onClick = onOpenEqualizer
                )
                HairlineSpacer()
                SettingsActionRow(
                    title = "Spatial 8D / 16D Studio",
                    subtitle = "Rotation cycle ${String.format("%.1f", dspConfig.rotationSpeedSeconds)}s",
                    onClick = onOpenSurroundStudio
                )
                HairlineSpacer()
                SettingsActionRow(
                    title = "Sound profiles",
                    subtitle = "${dspConfig.activeProfile.label} · ${dspConfig.activeProfile.tag}",
                    onClick = onOpenProfileSelector
                )
                HairlineSpacer()
                SettingsActionRow(
                    title = "Streaming quality",
                    subtitle = streamingQuality.name.lowercase().replaceFirstChar { it.uppercase() },
                    onClick = onOpenStreamingQualitySheet
                )
                HairlineSpacer()
                SettingsActionRow(
                    title = "Sleep timer",
                    subtitle = if (sleepTimerRemainingSeconds > 0) {
                        "${sleepTimerRemainingSeconds / 60}m ${(sleepTimerRemainingSeconds % 60)}s remaining"
                    } else {
                        "Off · Tap to set rotating dial"
                    },
                    onClick = onOpenSleepTimer
                )
            }
        }

        // 3. Account, Profile & Guides
        item {
            SettingsCardSection(jp = "手引き", title = "Pond & Walkthrough") {
                SettingsActionRow(
                    title = "Listening profile · $username",
                    subtitle = "${usageMetrics.totalPlays} plays · ${(usageMetrics.listeningTimeSeconds / 60)}m session",
                    onClick = onOpenProfile
                )
                HairlineSpacer()
                SettingsActionRow(
                    title = "Pond onboarding guide",
                    subtitle = "4-step Koi welcome & permissions",
                    onClick = onOpenFourStepOnboarding
                )
                HairlineSpacer()
                SettingsActionRow(
                    title = "Interactive tour",
                    subtitle = "Replay highlight walkthrough",
                    onClick = onReplayTutorial
                )
                HairlineSpacer()
                SettingsActionRow(
                    title = "System states & motion reference",
                    subtitle = "Offline banner, Koi loader & confirmations",
                    onClick = onOpenSystemStates
                )
            }
        }

        // 4. Storage, Offline & Permissions
        item {
            SettingsCardSection(jp = "保存", title = "Storage & Background") {
                SettingsActionRow(
                    title = "Offline downloads",
                    subtitle = "${usageMetrics.downloadedTracksCount} tracks · ${String.format("%.1f", usageMetrics.downloadsSizeMb)} MB",
                    onClick = onOpenDownloads
                )
                HairlineSpacer()
                SettingsActionRow(
                    title = "Clear audio & artwork cache",
                    subtitle = "${usageMetrics.cachedStreams} cached streams · ${String.format("%.1f", usageMetrics.estimatedCacheSizeMb)} MB",
                    onClick = { showClearCacheDialog = true }
                )
                HairlineSpacer()
                SettingsActionRow(
                    title = "Unrestricted background playback",
                    subtitle = if (isIgnoringBatteryOpt) "Enabled · Battery optimization ignored" else "Restricted · Tap to allow background audio",
                    onClick = {
                        BatteryOptimizationHelper.requestIgnoreBatteryOptimizations(context)
                    }
                )
            }
        }

        // 5. About & App Updates
        item {
            SettingsCardSection(jp = "更新", title = "About & Updates") {
                when (updateState) {
                    is UpdateUiState.Idle,
                    is UpdateUiState.UpToDate -> {
                        SettingsActionRow(
                            title = if (updateState is UpdateUiState.UpToDate) "Up to date" else "Check for updates",
                            subtitle = "Koi v${updateState.currentVersion} · Tap to check releases",
                            onClick = onCheckForUpdate
                        )
                    }
                    is UpdateUiState.Checking -> {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            KoiSwimmingLoader(size = 32.dp)
                            Text(
                                text = "Checking GitHub releases...",
                                style = KoiTypeTokens.BodyMd,
                                color = colors.onSurfaceVariant
                            )
                        }
                    }
                    is UpdateUiState.UpdateAvailable -> {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Update available: ${updateState.release.tagName}",
                                style = KoiTypeTokens.TitleMd,
                                color = colors.primary
                            )
                            Text(
                                text = updateState.release.name ?: "New version ready to download.",
                                style = KoiTypeTokens.BodyMd,
                                color = colors.onSurfaceVariant
                            )
                            Button(
                                onClick = {
                                    onDownloadUpdate(updateState.release, updateState.apkAsset)
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.primary,
                                    contentColor = colors.onPrimary
                                ),
                                shape = CircleShape,
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) {
                                Text("Download update", style = KoiTypeTokens.LabelLg)
                            }
                        }
                    }
                    is UpdateUiState.Downloading -> {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Downloading ${updateState.release.tagName} · ${(updateState.progress.coerceAtLeast(0f) * 100).toInt()}%",
                                style = KoiTypeTokens.TitleMd.tabularNums(),
                                color = colors.primary
                            )
                            LinearProgressIndicator(
                                progress = { updateState.progress.coerceIn(0f, 1f) },
                                color = colors.primary,
                                trackColor = colors.outline,
                                modifier = Modifier.fillMaxWidth().height(4.dp).clip(CircleShape)
                            )
                            Text(
                                text = "Cancel",
                                style = KoiTypeTokens.LabelLg,
                                color = colors.secondary,
                                modifier = Modifier.clickable { onCancelDownload() }.padding(vertical = 4.dp)
                            )
                        }
                    }
                    is UpdateUiState.ReadyToInstall -> {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Ready to install ${updateState.release.tagName}",
                                style = KoiTypeTokens.TitleMd,
                                color = colors.success
                            )
                            Button(
                                onClick = { onInstallUpdate(updateState.apkFile) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.primary,
                                    contentColor = colors.onPrimary
                                ),
                                shape = CircleShape,
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) {
                                Text("Install update", style = KoiTypeTokens.LabelLg)
                            }
                        }
                    }
                    is UpdateUiState.Error -> {
                        SettingsActionRow(
                            title = "Update check failed",
                            subtitle = "${updateState.message} · Tap to retry",
                            onClick = onCheckForUpdate
                        )
                    }
                }

                HairlineSpacer()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Privacy & local storage",
                        style = KoiTypeTokens.LabelMd,
                        color = colors.onSurfaceVariant
                    )
                    Text(
                        text = "No tracking · v${updateState.currentVersion}",
                        style = KoiTypeTokens.LabelMd.tabularNums(),
                        color = colors.subtleGold
                    )
                }
            }
        }
    }

    if (showClearCacheDialog) {
        KoiConfirmationDialog(
            title = "Clear temporary cache?",
            body = "Frees ${String.format("%.1f", usageMetrics.estimatedCacheSizeMb)} MB of temporary stream and lyric cache while keeping all downloaded songs intact.",
            keepLabel = "Keep",
            confirmLabel = "Clear cache",
            isDestructive = false,
            onDismiss = { showClearCacheDialog = false },
            onConfirm = {
                showClearCacheDialog = false
                onClearCacheClick()
            }
        )
    }
}

@Composable
private fun SettingsCardSection(
    jp: String,
    title: String,
    cardModifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = KoiTheme.colors
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = jp,
            style = KoiTypeTokens.JpAccent,
            color = colors.subtleGold
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = title,
            style = KoiTypeTokens.HeadlineMd,
            color = colors.onSurface
        )
        Spacer(modifier = Modifier.height(10.dp))
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = colors.surfaceContainer,
            border = BorderStroke(1.dp, colors.outline),
            modifier = cardModifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                content = content
            )
        }
    }
}

@Composable
private fun SettingsActionRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val colors = KoiTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = KoiTypeTokens.TitleMd,
                color = colors.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = KoiTypeTokens.BodyMd,
                color = colors.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            painter = painterResource(id = R.drawable.ic_skip_next),
            contentDescription = null,
            tint = colors.onSurfaceVariant,
            modifier = Modifier.size(14.dp)
        )
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = KoiTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = KoiTypeTokens.TitleMd,
                color = colors.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = KoiTypeTokens.BodyMd,
                color = colors.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = colors.onPrimary,
                checkedTrackColor = colors.primary,
                uncheckedThumbColor = colors.onSurfaceVariant,
                uncheckedTrackColor = colors.surfaceContainerHigh
            )
        )
    }
}

@Composable
private fun HairlineSpacer() {
    HorizontalDivider(
        thickness = 0.5.dp,
        color = KoiTheme.colors.outline.copy(alpha = 0.6f),
        modifier = Modifier.padding(vertical = 10.dp)
    )
}
