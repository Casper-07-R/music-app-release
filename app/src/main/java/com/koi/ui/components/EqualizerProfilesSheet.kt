package com.koi.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.koi.backend.audio.AudioDspConfig
import com.koi.backend.audio.AudioProfile
import com.koi.backend.audio.BassBoostFrequency
import com.koi.backend.audio.EqPresets
import com.koi.ui.R
import com.koi.ui.theme.KoiTheme
import com.koi.ui.theme.KoiTypeTokens
import com.koi.ui.theme.tabularNums
import kotlin.math.roundToInt

/**
 * Stitch Screen 13: Equalizer Tab
 * - Smooth pond wave frequency response curve (real biquad magnitude curve)
 * - 10 vertical water-line frequency sliders (31Hz..16kHz)
 * - Bass Boost & Treble Clarity tonal controls + Reverb level
 * - Preset pills + Save custom preset dialog
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EqualizerProfilesSheet(
    dspConfig: AudioDspConfig,
    selectedPreset: String,
    spectrumBands: FloatArray = FloatArray(10) { 0.05f },
    customPresets: Map<String, AudioDspConfig> = emptyMap(),
    showResetButton: Boolean = true,
    onSelectPreset: (String) -> Unit,
    onProfileSelect: (AudioProfile) -> Unit = {},
    onSaveCustomPreset: (String) -> Boolean = { false },
    onDeleteCustomPreset: (String) -> Unit = {},
    onResetEqualizer: () -> Unit = { onSelectPreset("Flat") },
    onConfigChange: (AudioDspConfig) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = KoiTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showSaveDialog by remember { mutableStateOf(false) }
    var presetNameInput by remember { mutableStateOf("") }

    val activeBands = remember(dspConfig.eqBands, selectedPreset) {
        if (dspConfig.eqBands.size == 10) dspConfig.eqBands else List(10) { 0f }
    }
    val responseCurve = remember(
        dspConfig.eqEnabled,
        activeBands,
        dspConfig.bassBoostEnabled,
        dspConfig.bassBoostGainDb,
        dspConfig.bassBoostFreq,
        dspConfig.trebleClarityDb
    ) {
        EqPresets.computeFrequencyResponseCurve(dspConfig, pointCount = 64, includeToneStage = true)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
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
        }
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
                        text = "音調 · 十帯域",
                        style = KoiTypeTokens.JpAccent,
                        color = colors.subtleGold
                    )
                    Text(
                        text = "Equalizer",
                        style = KoiTypeTokens.HeadlineLg,
                        color = colors.onSurface
                    )
                }

                Switch(
                    checked = dspConfig.eqEnabled,
                    onCheckedChange = { checked ->
                        onConfigChange(dspConfig.copy(eqEnabled = checked))
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = colors.onPrimary,
                        checkedTrackColor = colors.primary,
                        uncheckedThumbColor = colors.onSurfaceVariant,
                        uncheckedTrackColor = colors.surfaceContainerHigh
                    )
                )

                Spacer(modifier = Modifier.width(8.dp))

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(colors.surfaceContainerHigh)
                        .border(1.dp, colors.outline, CircleShape)
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_close),
                        contentDescription = "Close Equalizer",
                        tint = colors.onSurface,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            // Smooth Wave Curve Canvas
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = colors.surface,
                border = BorderStroke(1.dp, colors.outline)
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(112.dp)
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    val midY = size.height / 2f
                    // Zero dB hairline
                    drawLine(
                        color = colors.outline.copy(alpha = 0.65f),
                        start = Offset(0f, midY),
                        end = Offset(size.width, midY),
                        strokeWidth = 1.dp.toPx()
                    )

                    if (responseCurve.isNotEmpty()) {
                        val path = Path()
                        val fillPath = Path()
                        val count = responseCurve.size
                        responseCurve.forEachIndexed { idx, db ->
                            val x = (idx.toFloat() / (count - 1).coerceAtLeast(1)) * size.width
                            val norm = (-db / 14f).coerceIn(-1f, 1f)
                            val y = midY + norm * (size.height * 0.44f)
                            if (idx == 0) {
                                path.moveTo(x, y)
                                fillPath.moveTo(x, midY)
                                fillPath.lineTo(x, y)
                            } else {
                                path.lineTo(x, y)
                                fillPath.lineTo(x, y)
                            }
                            if (idx == count - 1) {
                                fillPath.lineTo(x, midY)
                                fillPath.close()
                            }
                        }
                        drawPath(
                            path = fillPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    colors.primary.copy(alpha = 0.22f),
                                    Color.Transparent
                                )
                            )
                        )
                        drawPath(
                            path = path,
                            color = if (dspConfig.eqEnabled) colors.primary else colors.onSurfaceVariant,
                            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                }
            }

            // Preset Pills Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                EqPresets.SPECS.take(10).forEach { spec ->
                    val isSelected = selectedPreset == spec.name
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
                            .clickable { onSelectPreset(spec.name) }
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = spec.name,
                            style = KoiTypeTokens.LabelMd,
                            color = if (isSelected) colors.onPrimary else colors.onSurfaceVariant
                        )
                    }
                }

                customPresets.keys.forEach { customName ->
                    val isSelected = selectedPreset == customName
                    Box(
                        modifier = Modifier
                            .defaultMinSize(minHeight = 40.dp)
                            .clip(CircleShape)
                            .background(if (isSelected) colors.success else colors.surfaceContainerHigh)
                            .border(
                                1.dp,
                                if (isSelected) colors.success else colors.outline,
                                CircleShape
                            )
                            .clickable { onSelectPreset(customName) }
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "$customName · Custom",
                            style = KoiTypeTokens.LabelMd,
                            color = if (isSelected) colors.onSuccess else colors.onSurface
                        )
                    }
                }
            }

            // 10-Band Vertical Water-Line Sliders
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(colors.surface)
                    .border(1.dp, colors.outline, RoundedCornerShape(24.dp))
                    .padding(horizontal = 8.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                EqPresets.FREQUENCY_LABELS.forEachIndexed { idx, freqLabel ->
                    val gainDb = activeBands.getOrElse(idx) { 0f }.coerceIn(-12f, 12f)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${gainDb.roundToInt()}",
                            style = KoiTypeTokens.LabelMd.tabularNums(),
                            color = if (dspConfig.eqEnabled) colors.onSurface else colors.onSurfaceVariant
                        )

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(vertical = 6.dp)
                                .pointerInput(idx, activeBands) {
                                    detectVerticalDragGestures { change, _ ->
                                        change.consume()
                                        val normY = (change.position.y / size.height.toFloat()).coerceIn(0f, 1f)
                                        val nextGain = (1f - normY) * 24f - 12f
                                        val nextBands = activeBands.toMutableList()
                                        if (idx in nextBands.indices) {
                                            nextBands[idx] = nextGain.coerceIn(-12f, 12f)
                                            onConfigChange(
                                                dspConfig.copy(
                                                    eqEnabled = true,
                                                    eqPreset = "Custom",
                                                    eqBands = nextBands
                                                )
                                            )
                                        }
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val cx = size.width / 2f
                                val frac = ((gainDb + 12f) / 24f).coerceIn(0f, 1f)
                                val thumbY = (1f - frac) * size.height
                                drawLine(
                                    color = colors.outline,
                                    start = Offset(cx, 0f),
                                    end = Offset(cx, size.height),
                                    strokeWidth = 3.dp.toPx(),
                                    cap = StrokeCap.Round
                                )
                                drawLine(
                                    color = if (dspConfig.eqEnabled) colors.primary else colors.onSurfaceVariant,
                                    start = Offset(cx, size.height / 2f),
                                    end = Offset(cx, thumbY),
                                    strokeWidth = 3.5.dp.toPx(),
                                    cap = StrokeCap.Round
                                )
                                drawCircle(
                                    color = colors.onSurface,
                                    radius = 5.5.dp.toPx(),
                                    center = Offset(cx, thumbY)
                                )
                            }
                        }

                        Text(
                            text = freqLabel,
                            style = KoiTypeTokens.LabelMd.tabularNums(),
                            color = colors.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            // Tone Boosters: Bass & Treble
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = colors.surfaceContainerHigh,
                border = BorderStroke(1.dp, colors.outline)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = "Bass boost", style = KoiTypeTokens.TitleMd, color = colors.onSurface)
                        Text(
                            text = "+${String.format("%.1f", dspConfig.bassBoostGainDb)} dB",
                            style = KoiTypeTokens.LabelLg.tabularNums(),
                            color = colors.primary
                        )
                    }
                    Slider(
                        value = dspConfig.bassBoostGainDb,
                        onValueChange = {
                            onConfigChange(dspConfig.copy(bassBoostGainDb = it, bassBoostEnabled = it > 0.1f))
                        },
                        valueRange = 0f..10f,
                        colors = SliderDefaults.colors(
                            thumbColor = colors.primary,
                            activeTrackColor = colors.primary,
                            inactiveTrackColor = colors.outline
                        )
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        BassBoostFrequency.values().forEach { freq ->
                            val isSelected = dspConfig.bassBoostFreq == freq
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (isSelected) colors.primary else colors.surfaceContainer)
                                    .border(1.dp, if (isSelected) colors.primary else colors.outline, CircleShape)
                                    .clickable { onConfigChange(dspConfig.copy(bassBoostFreq = freq)) }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = freq.shortLabel,
                                    style = KoiTypeTokens.LabelMd,
                                    color = if (isSelected) colors.onPrimary else colors.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = "Treble clarity", style = KoiTypeTokens.TitleMd, color = colors.onSurface)
                        Text(
                            text = "+${String.format("%.1f", dspConfig.trebleClarityDb)} dB",
                            style = KoiTypeTokens.LabelLg.tabularNums(),
                            color = colors.primary
                        )
                    }
                    Slider(
                        value = dspConfig.trebleClarityDb,
                        onValueChange = { onConfigChange(dspConfig.copy(trebleClarityDb = it)) },
                        valueRange = 0f..8f,
                        colors = SliderDefaults.colors(
                            thumbColor = colors.primary,
                            activeTrackColor = colors.primary,
                            inactiveTrackColor = colors.outline
                        )
                    )
                }
            }

            // Bottom Actions: Reset + Save Preset
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (showResetButton) {
                    Surface(
                        onClick = onResetEqualizer,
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
                }
                Button(
                    onClick = { showSaveDialog = true },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.primary,
                        contentColor = colors.onPrimary
                    ),
                    shape = CircleShape,
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                ) {
                    Text(text = "Save preset", style = KoiTypeTokens.LabelLg)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }

    if (showSaveDialog) {
        Dialog(onDismissRequest = { showSaveDialog = false }) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = colors.surfaceContainerHigh,
                border = BorderStroke(1.dp, colors.outline)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(text = "Save preset", style = KoiTypeTokens.HeadlineMd, color = colors.onSurface)
                    OutlinedTextField(
                        value = presetNameInput,
                        onValueChange = { presetNameInput = it },
                        singleLine = true,
                        placeholder = { Text("Preset name", style = KoiTypeTokens.BodyMd) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.primary,
                            unfocusedBorderColor = colors.outline,
                            focusedTextColor = colors.onSurface,
                            unfocusedTextColor = colors.onSurface
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { showSaveDialog = false }) {
                            Text("Cancel", style = KoiTypeTokens.LabelLg, color = colors.onSurfaceVariant)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                val trimmed = presetNameInput.trim()
                                if (trimmed.isNotBlank()) {
                                    onSaveCustomPreset(trimmed)
                                    presetNameInput = ""
                                    showSaveDialog = false
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.primary,
                                contentColor = colors.onPrimary
                            ),
                            shape = CircleShape
                        ) {
                            Text("Save", style = KoiTypeTokens.LabelLg)
                        }
                    }
                }
            }
        }
    }
}
