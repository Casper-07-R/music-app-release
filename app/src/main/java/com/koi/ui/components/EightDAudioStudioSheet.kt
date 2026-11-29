package com.koi.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.koi.backend.audio.AudioDspConfig
import com.koi.backend.audio.AudioProfile
import com.koi.backend.audio.SpatialMode
import com.koi.ui.R
import com.koi.ui.theme.KoiTheme
import com.koi.ui.theme.KoiTypeTokens
import com.koi.ui.theme.tabularNums
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Stitch Screen 13: Spatial 8D/16D Audio Studio Sheet
 * - Spatial Mode pills: Stereo (Off) | 8D Spatial | 16D Dual
 * - Concentric Aquatic Teal pond ripples with orbiting Koi visualizer
 * - Rotation speed, Pan depth, Reverb ambience sliders
 * - Acoustic Profile quick selector & Equalizer switch button
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EightDAudioStudioSheet(
    dspConfig: AudioDspConfig,
    rotationAngleDegrees: Float,
    spectrumBands: FloatArray,
    sleepTimerRemainingSeconds: Int,
    onConfigChange: (AudioDspConfig) -> Unit,
    onSelectSpatialMode: (SpatialMode) -> Unit = {},
    onProfileSelect: (AudioProfile) -> Unit = {},
    onResetProfile: (AudioProfile) -> Unit = {},
    onResetToFlat: () -> Unit,
    onOpenEqualizer: () -> Unit = {},
    onSetSleepTimer: (Int) -> Unit,
    onOpenSleepTimer: () -> Unit = {},
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KoiTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val density = LocalDensity.current

    ModalBottomSheet(
        onDismissRequest = onClose,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        containerColor = colors.surfaceContainer,
        scrimColor = colors.surface.copy(alpha = 0.72f),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 4.dp)
                    .width(42.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(colors.outline)
            )
        },
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "立体音響 · 波紋",
                        style = KoiTypeTokens.JpAccent,
                        color = colors.subtleGold
                    )
                    Text(
                        text = "Spatial Studio",
                        style = KoiTypeTokens.HeadlineLg,
                        color = colors.onSurface
                    )
                }

                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(colors.surfaceContainerHigh)
                        .border(1.dp, colors.outline, CircleShape)
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_close),
                        contentDescription = "Close Spatial Studio",
                        tint = colors.onSurface,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            // Spatial Mode Selector Pills
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CircleShape)
                    .background(colors.surface)
                    .border(1.dp, colors.outline, CircleShape)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf(
                    SpatialMode.OFF to "Stereo",
                    SpatialMode.MODE_8D to "8D Spatial",
                    SpatialMode.MODE_16D to "16D Dual"
                ).forEach { (mode, label) ->
                    val isSelected = dspConfig.spatialMode == mode
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 42.dp)
                            .clip(CircleShape)
                            .background(if (isSelected) colors.success else Color.Transparent)
                            .clickable { onSelectSpatialMode(mode) }
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = KoiTypeTokens.LabelMd,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) colors.onSuccess else colors.onSurfaceVariant
                        )
                    }
                }
            }

            // Concentric Aquatic Teal Ripples & Orbiting Koi Visualizer
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = colors.surface,
                border = BorderStroke(1.dp, colors.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val tealColor = if (dspConfig.spatialMode != SpatialMode.OFF) colors.success else colors.outline
                        listOf(34.dp, 60.dp, 86.dp).forEachIndexed { idx, rDp ->
                            drawCircle(
                                color = tealColor.copy(alpha = (0.55f - idx * 0.14f).coerceAtLeast(0.15f)),
                                radius = rDp.toPx(),
                                center = Offset(cx, cy),
                                style = Stroke(width = 1.2.dp.toPx())
                            )
                        }
                    }

                    if (dspConfig.spatialMode != SpatialMode.OFF) {
                        val orbitRadius = with(density) { 68.dp.toPx() }
                        val rad = Math.toRadians(rotationAngleDegrees.toDouble())
                        Box(
                            modifier = Modifier
                                .offset {
                                    IntOffset(
                                        x = (orbitRadius * cos(rad)).roundToInt(),
                                        y = (orbitRadius * sin(rad)).roundToInt()
                                    )
                                }
                                .size(28.dp)
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                rotate(degrees = rotationAngleDegrees + 90f) {
                                    val drawH = size.width * (24f / 28f)
                                    drawRealisticTopDownKoi(
                                        hiPrimaryColor = colors.success,
                                        hiDeepColor = Color(0xFF1B5E59),
                                        width = size.width,
                                        height = drawH,
                                        top = (size.height - drawH) * 0.5f,
                                        pearlColor = colors.moonlightPearl,
                                        outlineColor = Color(0xFF141824),
                                        isDarkSurface = colors.isDark,
                                        swimTimeSec = rotationAngleDegrees * 0.08f,
                                        motionWeight = 1f
                                    )
                                }
                            }
                        }
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = when (dspConfig.spatialMode) {
                                SpatialMode.OFF -> "Direct Stereo"
                                SpatialMode.MODE_8D -> "8D Orbit"
                                SpatialMode.MODE_16D -> "16D Dual"
                            },
                            style = KoiTypeTokens.TitleLg,
                            color = colors.onSurface
                        )
                        Text(
                            text = if (dspConfig.spatialMode == SpatialMode.OFF) "Tap 8D or 16D above"
                            else "${String.format("%.1f", dspConfig.rotationSpeedSeconds)}s orbit",
                            style = KoiTypeTokens.LabelMd.tabularNums(),
                            color = colors.onSurfaceVariant
                        )
                    }
                }
            }

            // Spatial Rotation & Ambience Controls
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = colors.surfaceContainerHigh,
                border = BorderStroke(1.dp, colors.outline)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SpatialSliderRow(
                        label = "Rotation cycle",
                        valueText = "${String.format("%.1f", dspConfig.rotationSpeedSeconds)}s",
                        value = dspConfig.rotationSpeedSeconds,
                        valueRange = 4f..20f,
                        onValueChange = { onConfigChange(dspConfig.copy(rotationSpeedSeconds = it)) }
                    )
                    SpatialSliderRow(
                        label = "Pan intensity",
                        valueText = "${(dspConfig.panDepth * 100).toInt()}%",
                        value = dspConfig.panDepth,
                        valueRange = 0f..1f,
                        onValueChange = { onConfigChange(dspConfig.copy(panDepth = it)) }
                    )
                    SpatialSliderRow(
                        label = "Pond reverb",
                        valueText = "${(dspConfig.reverbLevel * 100).toInt()}%",
                        value = dspConfig.reverbLevel,
                        valueRange = 0f..0.75f,
                        onValueChange = { onConfigChange(dspConfig.copy(reverbLevel = it)) }
                    )
                }
            }

            // Acoustic Profiles
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AudioProfile.values().forEach { profile ->
                    val isSelected = dspConfig.activeProfile == profile
                    Box(
                        modifier = Modifier
                            .defaultMinSize(minHeight = 40.dp)
                            .clip(CircleShape)
                            .background(if (isSelected) colors.primary else colors.surfaceContainerHigh)
                            .border(
                                1.dp,
                                if (isSelected) colors.primary else colors.outline,
                                CircleShape
                            )
                            .clickable { onProfileSelect(profile) }
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = profile.label,
                            style = KoiTypeTokens.LabelMd,
                            color = if (isSelected) colors.onPrimary else colors.onSurfaceVariant
                        )
                    }
                }
            }

            // Bottom Quick Row: Open 10-Band EQ + Reset Flat
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    onClick = onResetToFlat,
                    shape = CircleShape,
                    color = colors.surfaceContainerHigh,
                    border = BorderStroke(1.dp, colors.outline),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(12.dp)) {
                        Text(text = "Reset flat", style = KoiTypeTokens.LabelLg, color = colors.onSurface)
                    }
                }
                Button(
                    onClick = onOpenEqualizer,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.primary,
                        contentColor = colors.onPrimary
                    ),
                    shape = CircleShape,
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                ) {
                    Text(
                        text = if (dspConfig.eqEnabled) "EQ: ${dspConfig.eqPreset}" else "Open Equalizer",
                        style = KoiTypeTokens.LabelLg
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
private fun SpatialSliderRow(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    val colors = KoiTheme.colors
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = label, style = KoiTypeTokens.TitleMd, color = colors.onSurface)
            Text(text = valueText, style = KoiTypeTokens.LabelLg.tabularNums(), color = colors.success)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = colors.success,
                activeTrackColor = colors.success,
                inactiveTrackColor = colors.outline
            )
        )
    }
}
