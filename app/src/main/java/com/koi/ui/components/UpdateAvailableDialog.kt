package com.koi.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.koi.backend.update.GitHubAsset
import com.koi.backend.update.GitHubRelease
import com.koi.backend.update.UpdateUiState
import com.koi.ui.R
import com.koi.ui.theme.KoiAccent
import com.koi.ui.theme.KoiTheme
import com.koi.ui.theme.KoiThemeMode
import com.koi.ui.theme.KoiTypeTokens
import com.koi.ui.theme.SakuraOnSurface
import com.koi.ui.theme.SakuraOnSurfaceVariant
import com.koi.ui.theme.SoftStone
import com.koi.ui.theme.WarmIvory
import com.koi.ui.theme.DeepIndigo
import com.koi.ui.theme.MidnightOnSurface
import com.koi.ui.theme.MidnightOnSurfaceVariant
import com.koi.ui.theme.PondBlack
import com.koi.ui.theme.tabularNums
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun UpdateAvailableDialog(
    updateState: UpdateUiState,
    onUpdate: (GitHubRelease, GitHubAsset) -> Unit,
    onCancelDownload: () -> Unit,
    onInstallUpdate: (File) -> Unit,
    onLater: () -> Unit
) {
    val colors = KoiTheme.colors
    Dialog(
        onDismissRequest = onLater,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = false
        )
    ) {
        Surface(
            shape = RoundedCornerShape(32.dp),
            color = colors.surfaceContainer,
            tonalElevation = 0.dp,
            border = BorderStroke(1.dp, colors.outline),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp)
                .heightIn(max = 680.dp)
        ) {
            when (updateState) {
                is UpdateUiState.UpdateAvailable -> {
                    InteractiveUpdateWalkthrough(
                        currentVersion = updateState.currentVersion,
                        release = updateState.release,
                        apkAsset = updateState.apkAsset,
                        onUpdate = { onUpdate(updateState.release, updateState.apkAsset) },
                        onLater = onLater
                    )
                }

                is UpdateUiState.Downloading -> {
                    DownloadingUpdateContent(
                        release = updateState.release,
                        progress = updateState.progress,
                        downloadedBytes = updateState.downloadedBytes,
                        totalBytes = updateState.totalBytes,
                        onCancel = onCancelDownload,
                        onLater = onLater
                    )
                }

                is UpdateUiState.ReadyToInstall -> {
                    ReadyToInstallContent(
                        release = updateState.release,
                        apkFile = updateState.apkFile,
                        onInstall = { onInstallUpdate(updateState.apkFile) },
                        onLater = onLater
                    )
                }

                else -> Unit
            }
        }
    }
}

/**
 * Interactive multi-page walkthrough for new update details.
 */
@Composable
private fun InteractiveUpdateWalkthrough(
    currentVersion: String,
    release: GitHubRelease,
    apkAsset: GitHubAsset,
    onUpdate: () -> Unit,
    onLater: () -> Unit
) {
    val colors = KoiTheme.colors
    val coroutineScope = rememberCoroutineScope()
    val features = remember(release) {
        UpdateFeatureParser.parse(release)
    }
    val pageCount = features.size
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { pageCount })
    val isLastPage = pagerState.currentPage == pageCount - 1

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 1. Top Header Bar: Version Tag Pill & Close Button
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val infiniteTransition = rememberInfiniteTransition(label = "pulse")
            val pulseAlpha by infiniteTransition.animateFloat(
                initialValue = 0.45f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(900, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "dotPulse"
            )

            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(colors.surfaceContainerHigh)
                    .border(1.dp, colors.outline, CircleShape)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(colors.primary.copy(alpha = pulseAlpha))
                )
                Spacer(modifier = Modifier.width(7.dp))
                Text(
                    text = "KOI ${release.tagName.uppercase()} • WHAT'S NEW",
                    style = KoiTypeTokens.LabelMd,
                    fontWeight = FontWeight.Bold,
                    color = colors.subtleGold
                )
            }

            IconButton(
                onClick = onLater,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(colors.surfaceContainerHigh)
                    .border(1.dp, colors.outline, CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Close",
                    tint = colors.onSurface,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // 2. Segmented Progress Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            for (i in 0 until pageCount) {
                val isCompleted = i <= pagerState.currentPage
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(3.5.dp)
                        .clip(CircleShape)
                        .background(if (isCompleted) colors.primary else colors.outline)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "UPDATE ${pagerState.currentPage + 1} OF $pageCount",
                style = KoiTypeTokens.LabelMd.tabularNums(),
                fontWeight = FontWeight.Bold,
                color = colors.primary
            )

            Text(
                text = if (!isLastPage) "Swipe or tap Next" else "Ready to install",
                style = KoiTypeTokens.LabelMd,
                color = if (!isLastPage) colors.onSurfaceVariant else colors.subtleGold
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // 3. Horizontal Pager
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize()
            ) { pageIndex ->
                UpdateFeaturePage(
                    feature = features[pageIndex],
                    currentVersion = currentVersion,
                    release = release
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // 4. Bottom Action Bar
        if (!isLastPage) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (pagerState.currentPage > 0) {
                    OutlinedButton(
                        onClick = {
                            coroutineScope.launch {
                                pagerState.animateScrollToPage(pagerState.currentPage - 1)
                            }
                        },
                        modifier = Modifier
                            .height(48.dp)
                            .width(52.dp),
                        contentPadding = PaddingValues(0.dp),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, colors.outline),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.onSurface)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Previous Feature",
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Button(
                    onClick = {
                        coroutineScope.launch {
                            pagerState.animateScrollToPage(pagerState.currentPage + 1)
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.primary,
                        contentColor = colors.onPrimary
                    )
                ) {
                    Text(
                        text = "Next",
                        style = KoiTypeTokens.LabelLg
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "Next",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onLater,
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "Remind me later",
                        style = KoiTypeTokens.LabelMd,
                        color = colors.onSurfaceVariant
                    )
                }

                TextButton(
                    onClick = {
                        coroutineScope.launch {
                            pagerState.animateScrollToPage(pageCount - 1)
                        }
                    },
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "Skip to update →",
                        style = KoiTypeTokens.LabelMd,
                        fontWeight = FontWeight.Bold,
                        color = colors.subtleGold
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Button(
                    onClick = onUpdate,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.primary,
                        contentColor = colors.onPrimary
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = "Update Now",
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    val sizeLabel = if (apkAsset.size > 0) " • ${formatFileSize(apkAsset.size)}" else ""
                    Text(
                        text = "Update Now$sizeLabel",
                        style = KoiTypeTokens.LabelLg.tabularNums()
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (pageCount > 1) {
                        OutlinedButton(
                            onClick = {
                                coroutineScope.launch {
                                    pagerState.animateScrollToPage(pagerState.currentPage - 1)
                                }
                            },
                            modifier = Modifier
                                .weight(0.42f)
                                .height(46.dp),
                            shape = CircleShape,
                            border = BorderStroke(1.dp, colors.outline),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.onSurface)
                        ) {
                            Text(
                                text = "← Back",
                                style = KoiTypeTokens.LabelMd
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onLater,
                        modifier = Modifier
                            .weight(if (pageCount > 1) 0.58f else 1f)
                            .height(46.dp),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, colors.outline),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.onSurfaceVariant)
                    ) {
                        Text(
                            text = "Later",
                            style = KoiTypeTokens.LabelLg
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UpdateFeaturePage(
    feature: UpdateFeatureItem,
    currentVersion: String,
    release: GitHubRelease,
    modifier: Modifier = Modifier
) {
    val colors = KoiTheme.colors
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.Start
    ) {
        Spacer(modifier = Modifier.height(4.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(feature.badgeColor.copy(alpha = 0.16f))
                    .border(1.dp, feature.badgeColor.copy(alpha = 0.50f), CircleShape)
                    .padding(horizontal = 9.dp, vertical = 3.dp)
            ) {
                Text(
                    text = feature.categoryLabel,
                    style = KoiTypeTokens.LabelMd,
                    fontWeight = FontWeight.Bold,
                    color = feature.badgeColor
                )
            }

            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(colors.surfaceContainerHigh)
                    .border(1.dp, colors.outline, CircleShape)
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = feature.tag,
                    style = KoiTypeTokens.LabelMd,
                    fontWeight = FontWeight.Bold,
                    color = colors.subtleGold
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            Text(
                text = "v$currentVersion → ${release.tagName}",
                style = KoiTypeTokens.LabelMd.tabularNums(),
                color = colors.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = feature.title,
            style = KoiTypeTokens.HeadlineMd,
            color = colors.onSurface
        )

        Spacer(modifier = Modifier.height(3.dp))

        Text(
            text = feature.subtitle,
            style = KoiTypeTokens.BodyMd,
            color = colors.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(12.dp))

        when (feature.type) {
            UpdateFeatureType.VISUAL_THEME -> {
                InteractiveThemePreviewDemo()
                Spacer(modifier = Modifier.height(12.dp))
            }

            UpdateFeatureType.AUDIO_8D -> {
                InteractiveAudio8DDemo(accentColor = colors.primary)
                Spacer(modifier = Modifier.height(12.dp))
            }

            UpdateFeatureType.SLEEP_TIMER -> {
                InteractiveSleepTimerDemo(accentColor = colors.primary)
                Spacer(modifier = Modifier.height(12.dp))
            }

            else -> Unit
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = colors.surfaceContainerHigh,
            border = BorderStroke(1.dp, colors.outline)
        ) {
            Text(
                text = feature.description,
                style = KoiTypeTokens.BodyMd,
                color = colors.onSurface,
                modifier = Modifier.padding(14.dp)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(colors.surface)
                .border(1.dp, colors.outline, RoundedCornerShape(16.dp))
                .padding(horizontal = 12.dp, vertical = 9.dp)
        ) {
            Text(
                text = feature.tip,
                style = KoiTypeTokens.LabelMd,
                color = colors.subtleGold
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
    }
}

/**
 * Interactive preview card for Koi 2.0's dual-theme pond atmospheres & 4 Koi accents.
 */
@Composable
private fun InteractiveThemePreviewDemo() {
    val colors = KoiTheme.colors
    var previewMode by remember {
        mutableStateOf(if (colors.isDark) KoiThemeMode.MIDNIGHT_KOI else KoiThemeMode.SAKURA_DAYLIGHT)
    }
    var previewAccent by remember { mutableStateOf(colors.accent) }

    val isDarkPreview = previewMode != KoiThemeMode.SAKURA_DAYLIGHT
    val cardBg = if (isDarkPreview) PondBlack else WarmIvory
    val cardSurface = if (isDarkPreview) DeepIndigo else SoftStone
    val cardText = if (isDarkPreview) MidnightOnSurface else SakuraOnSurface
    val cardSubtext = if (isDarkPreview) MidnightOnSurfaceVariant else SakuraOnSurfaceVariant
    val accentColor = if (isDarkPreview) previewAccent.darkPrimary else previewAccent.lightPrimary

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = cardBg,
        border = BorderStroke(1.dp, colors.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ColorLens,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (isDarkPreview) "夜池 · Midnight Koi" else "桜昼 · Sakura Day",
                        style = KoiTypeTokens.LabelMd,
                        fontWeight = FontWeight.Bold,
                        color = cardText
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        KoiThemeMode.MIDNIGHT_KOI to "Midnight",
                        KoiThemeMode.SAKURA_DAYLIGHT to "Sakura"
                    ).forEach { (mode, label) ->
                        val selected = previewMode == mode
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (selected) accentColor else cardSurface)
                                .clickable { previewMode = mode }
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = label,
                                style = KoiTypeTokens.LabelMd,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) {
                                    if (isDarkPreview) PondBlack else Color.White
                                } else cardSubtext
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(cardSurface)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = previewAccent.label,
                        style = KoiTypeTokens.TitleMd,
                        color = cardText
                    )
                    Text(
                        text = "Tap a Koi swatch to preview",
                        style = KoiTypeTokens.LabelMd,
                        color = cardSubtext
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KoiAccent.values().forEach { accent ->
                        val selected = accent == previewAccent
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .border(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) cardText else cardSubtext.copy(alpha = 0.4f),
                                    shape = CircleShape
                                )
                                .clickable { previewAccent = accent }
                                .padding(3.dp)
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
    }
}

/**
 * Interactive 360-degree Binaural Audio Orbit & Soundwave Visualizer.
 */
@Composable
private fun InteractiveAudio8DDemo(accentColor: Color) {
    val colors = KoiTheme.colors
    var isSimulating by remember { mutableStateOf(true) }
    var orbitSpeed by remember { mutableFloatStateOf(1f) }

    val infiniteTransition = rememberInfiniteTransition(label = "8DAudioDemo")
    val orbitAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = (5000 / orbitSpeed).toInt(),
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbitAngle"
    )

    val bar1 by infiniteTransition.animateFloat(0.2f, 0.9f, infiniteRepeatable(tween(380, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "b1")
    val bar2 by infiniteTransition.animateFloat(0.4f, 1.0f, infiniteRepeatable(tween(290, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "b2")
    val bar3 by infiniteTransition.animateFloat(0.3f, 0.85f, infiniteRepeatable(tween(440, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "b3")
    val bar4 by infiniteTransition.animateFloat(0.5f, 0.95f, infiniteRepeatable(tween(340, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "b4")
    val bar5 by infiniteTransition.animateFloat(0.35f, 0.8f, infiniteRepeatable(tween(410, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "b5")

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(126.dp)
                    .padding(4.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val radius = size.minDimension / 2.3f
                    val center = Offset(size.width / 2f, size.height / 2f)

                    drawCircle(
                        color = colors.outline,
                        radius = radius,
                        center = center,
                        style = Stroke(
                            width = 1.6.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                        )
                    )

                    val currentRad = Math.toRadians((if (isSimulating) orbitAngle else 45f).toDouble())
                    val orbX = center.x + radius * cos(currentRad).toFloat()
                    val orbY = center.y + radius * sin(currentRad).toFloat()

                    drawCircle(
                        color = accentColor.copy(alpha = 0.30f),
                        radius = 12.dp.toPx(),
                        center = Offset(orbX, orbY)
                    )
                    drawCircle(
                        color = accentColor,
                        radius = 6.dp.toPx(),
                        center = Offset(orbX, orbY)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(colors.surfaceContainerHigh)
                        .border(1.dp, colors.outline, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_headphones),
                        contentDescription = "Listener",
                        tint = accentColor,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            val positionText = when {
                !isSimulating -> "Simulation Paused"
                orbitAngle in 315f..360f || orbitAngle in 0f..45f -> "Front (Direct Center)"
                orbitAngle in 45f..135f -> "Right Ear (Binaural Panning)"
                orbitAngle in 135f..225f -> "Rear Dimension (360° Orbit)"
                else -> "Left Ear (Binaural Panning)"
            }

            Text(
                text = positionText,
                style = KoiTypeTokens.LabelMd,
                fontWeight = FontWeight.Bold,
                color = colors.subtleGold
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .height(20.dp)
                    .padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                val heights = if (isSimulating) {
                    listOf(bar1, bar2, bar3, bar4, bar5)
                } else {
                    listOf(0.2f, 0.2f, 0.2f, 0.2f, 0.2f)
                }

                heights.forEach { frac ->
                    Box(
                        modifier = Modifier
                            .width(5.dp)
                            .fillMaxHeight(frac)
                            .clip(CircleShape)
                            .background(accentColor)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(1f to "1x", 2f to "2x", 0.5f to "Slow").forEach { (speedVal, label) ->
                        val isSelected = orbitSpeed == speedVal
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (isSelected) colors.primary else colors.surfaceContainerHigh)
                                .border(1.dp, if (isSelected) colors.primary else colors.outline, CircleShape)
                                .clickable { orbitSpeed = speedVal }
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = label,
                                style = KoiTypeTokens.LabelMd,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) colors.onPrimary else colors.onSurfaceVariant
                            )
                        }
                    }
                }

                Button(
                    onClick = { isSimulating = !isSimulating },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    modifier = Modifier.height(34.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isSimulating) colors.surfaceContainerHigh else colors.primary,
                        contentColor = if (isSimulating) colors.onSurface else colors.onPrimary
                    )
                ) {
                    Icon(
                        imageVector = if (isSimulating) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = "Toggle Simulation",
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (isSimulating) "Pause" else "Simulate",
                        style = KoiTypeTokens.LabelMd,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

/**
 * Interactive Sleep Timer Demo Widget.
 */
@Composable
private fun InteractiveSleepTimerDemo(accentColor: Color) {
    val colors = KoiTheme.colors
    var selectedMinutes by remember { mutableIntStateOf(30) }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Bedtime,
                        contentDescription = "Sleep Timer",
                        tint = accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "3-Ring Sleep Dial",
                        style = KoiTypeTokens.LabelLg,
                        color = colors.onSurface
                    )
                }

                Text(
                    text = "${selectedMinutes}m selected",
                    style = KoiTypeTokens.LabelMd.tabularNums(),
                    fontWeight = FontWeight.Bold,
                    color = accentColor
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(15, 30, 45, 60).forEach { mins ->
                    val isSelected = selectedMinutes == mins
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .background(if (isSelected) accentColor else colors.surfaceContainerHigh)
                            .border(
                                1.dp,
                                if (isSelected) accentColor else colors.outline,
                                CircleShape
                            )
                            .clickable { selectedMinutes = mins }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${mins}m",
                            style = KoiTypeTokens.LabelMd.tabularNums(),
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) colors.onPrimary else colors.onSurface
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.surfaceContainerHigh)
                    .padding(10.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Volume Fade Curve",
                            style = KoiTypeTokens.LabelMd,
                            fontWeight = FontWeight.Bold,
                            color = colors.subtleGold
                        )
                        Text(
                            text = "100% → 0% final 60s",
                            style = KoiTypeTokens.LabelMd,
                            color = colors.onSurfaceVariant
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        colors.primary,
                                        colors.subtleGold,
                                        colors.outline.copy(alpha = 0.35f)
                                    )
                                )
                            )
                    )

                    Text(
                        text = "Rotate Hours, Minutes, and Seconds rings smoothly with gentle fade-out.",
                        style = KoiTypeTokens.LabelMd,
                        color = colors.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun DownloadingUpdateContent(
    release: GitHubRelease,
    progress: Float,
    downloadedBytes: Long,
    totalBytes: Long,
    onCancel: () -> Unit,
    onLater: () -> Unit
) {
    val colors = KoiTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        val infiniteTransition = rememberInfiniteTransition(label = "downloadPulse")
        val pulseScale by infiniteTransition.animateFloat(
            initialValue = 0.95f,
            targetValue = 1.05f,
            animationSpec = infiniteRepeatable(
                animation = tween(800, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "pulseScale"
        )

        Box(
            modifier = Modifier
                .scale(pulseScale)
                .size(62.dp)
                .clip(CircleShape)
                .background(colors.primary.copy(alpha = 0.16f))
                .border(1.dp, colors.primary, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Download,
                contentDescription = "Downloading",
                tint = colors.primary,
                modifier = Modifier.size(30.dp)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Downloading Update",
            style = KoiTypeTokens.HeadlineMd,
            color = colors.onSurface,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = release.name ?: release.tagName,
            style = KoiTypeTokens.BodyMd,
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(22.dp))

        val progressFraction = if (progress >= 0f) progress.coerceIn(0f, 1f) else 0f
        LinearProgressIndicator(
            progress = { progressFraction },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape),
            color = colors.primary,
            trackColor = colors.outline
        )

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val pctText = if (progress >= 0f) "${(progress * 100).toInt()}%" else "Connecting..."
            Text(
                text = pctText,
                style = KoiTypeTokens.LabelLg.tabularNums(),
                color = colors.subtleGold
            )

            if (totalBytes > 0) {
                Text(
                    text = "${formatFileSize(downloadedBytes)} / ${formatFileSize(totalBytes)}",
                    style = KoiTypeTokens.LabelMd.tabularNums(),
                    color = colors.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onLater,
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp),
                shape = CircleShape,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.onSurfaceVariant),
                border = BorderStroke(1.dp, colors.outline)
            ) {
                Text(text = "Later", style = KoiTypeTokens.LabelLg)
            }

            Button(
                onClick = onCancel,
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.surfaceContainerHigh,
                    contentColor = colors.onSurface
                )
            ) {
                Text(text = "Cancel", style = KoiTypeTokens.LabelLg)
            }
        }
    }
}

@Composable
private fun ReadyToInstallContent(
    release: GitHubRelease,
    apkFile: File,
    onInstall: () -> Unit,
    onLater: () -> Unit
) {
    val colors = KoiTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(62.dp)
                .clip(CircleShape)
                .background(colors.success.copy(alpha = 0.16f))
                .border(1.dp, colors.success, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = "Ready to Install",
                tint = colors.success,
                modifier = Modifier.size(32.dp)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Update Downloaded",
            style = KoiTypeTokens.HeadlineMd,
            color = colors.onSurface,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = "${release.name ?: release.tagName} is ready to install (${formatFileSize(apkFile.length())}).",
            style = KoiTypeTokens.BodyMd,
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(14.dp))

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = colors.surfaceContainerHigh,
            border = BorderStroke(1.dp, colors.outline)
        ) {
            Text(
                text = "Tap 'Install' to launch the Android package installer. If prompted, allow 'Install unknown apps' for Koi.",
                style = KoiTypeTokens.BodyMd,
                color = colors.onSurfaceVariant,
                modifier = Modifier.padding(12.dp)
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onLater,
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp),
                shape = CircleShape,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.onSurfaceVariant),
                border = BorderStroke(1.dp, colors.outline)
            ) {
                Text(text = "Later", style = KoiTypeTokens.LabelLg)
            }

            Button(
                onClick = onInstall,
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primary,
                    contentColor = colors.onPrimary
                )
            ) {
                Text(text = "Install", style = KoiTypeTokens.LabelLg)
            }
        }
    }
}

@Composable
fun UpdateChangelogView(
    body: String?,
    modifier: Modifier = Modifier
) {
    val colors = KoiTheme.colors
    val cleanBody = body?.replace("\r\n", "\n")?.trim()
    val lines = remember(cleanBody) {
        cleanBody?.lines()?.map { it.trim() }?.filter { it.isNotBlank() } ?: emptyList()
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        for (line in lines) {
            Text(
                text = line,
                style = KoiTypeTokens.BodyMd,
                color = colors.onSurfaceVariant
            )
        }
    }
}

private fun formatFileSize(bytes: Long): String {
    if (bytes <= 0) return "0 MB"
    val mb = bytes.toDouble() / (1024.0 * 1024.0)
    return if (mb >= 1.0) {
        String.format(Locale.US, "%.1f MB", mb)
    } else {
        val kb = bytes.toDouble() / 1024.0
        String.format(Locale.US, "%.0f KB", kb)
    }
}
