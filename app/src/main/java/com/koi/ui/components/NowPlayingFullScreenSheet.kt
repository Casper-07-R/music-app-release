package com.koi.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.koi.ui.R
import com.koi.ui.model.Track
import com.koi.ui.theme.KoiSpacing
import com.koi.ui.theme.KoiTheme
import com.koi.ui.theme.KoiTypeTokens
import com.koi.ui.theme.rememberPrefersReducedMotion
import com.koi.ui.theme.tabularNums
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

private enum class NowPlayingMode(val label: String) {
    PLAYER("Player"),
    QUEUE("Queue"),
    LYRICS("Lyrics")
}

private data class OrbitingKoiSpec(
    val laneRadiusDp: Float,
    val sizeDp: Float,
    val angleDeg: Float,
    val directionSign: Float,
    val swimTimeSec: Float,
    val patternVariant: Int,
    val hiPrimary: Color,
    val hiDeep: Color,
    val pearlColor: Color
)

/**
 * Smooth stochastic koi velocity controller alternating organically between relaxed
 * pond coasting and energetic tail surges while pausing cleanly in place.
 */
private class KoiVelocityModulator(
    initialSpeed: Float,
    private val minSpeed: Float,
    private val maxSpeed: Float
) {
    var currentSpeed: Float = initialSpeed
        private set
    private var targetSpeed: Float = initialSpeed
    private var nextChangeTimerSec: Float = 0.9f

    fun step(dtSec: Float): Float {
        nextChangeTimerSec -= dtSec
        if (nextChangeTimerSec <= 0f) {
            nextChangeTimerSec = 0.9f + Random.nextFloat() * 2.3f
            val u = Random.nextFloat()
            targetSpeed = if (u < 0.35f) {
                minSpeed + (maxSpeed - minSpeed) * 0.25f * Random.nextFloat()
            } else {
                minSpeed + (maxSpeed - minSpeed) * (0.35f + 0.65f * Random.nextFloat())
            }
        }
        val blend = (1f - exp(-2.3f * dtSec)).coerceIn(0f, 1f)
        currentSpeed += (targetSpeed - currentSpeed) * blend
        return currentSpeed
    }
}

/**
 * Stitch Screens 11 & 12: Now Playing (Midnight Koi & Sakura Daylight)
 * - Mode switcher: Player | Queue | Lyrics
 * - Circular artwork with concentric ripple rings and slow orbiting Koi glyph (24s orbit)
 * - Custom pond scrubber with KoiScrubberThumb & tabular numerals
 * - Dominant 64dp circular Play/Pause control + balanced utility bar
 * - Queue manager with KoiConfirmationDialog before clearing
 * - Editorial live-synced Lyrics viewer with tap-to-seek and offset nudge
 */
@Composable
fun NowPlayingFullScreenSheet(
    track: Track,
    isPlaying: Boolean,
    isBuffering: Boolean = false,
    isFindingLyrics: Boolean = false,
    currentPositionSeconds: Float,
    isShuffleActive: Boolean,
    isRepeatActive: Boolean,
    onCloseClick: () -> Unit,
    onPlayPauseClick: () -> Unit,
    onSkipNextClick: () -> Unit,
    onSkipPrevClick: () -> Unit,
    onEqClick: () -> Unit,
    onShuffleClick: () -> Unit,
    onRepeatClick: () -> Unit,
    onSeek: (Float) -> Unit,
    isDownloaded: Boolean = false,
    isDownloading: Boolean = false,
    downloadProgressFraction: Float = 0f,
    isEightDActive: Boolean = false,
    eightDLabel: String = "8D",
    activeProfileName: String = "",
    isEqActive: Boolean = false,
    onDownloadClick: () -> Unit = {},
    onEightDClick: () -> Unit = {},
    onEightDLongClick: () -> Unit = {},
    onAddToPlaylistClick: () -> Unit = {},
    onToggleLikeClick: () -> Unit = {},
    sleepTimerRemainingSeconds: Int = 0,
    onOpenSleepTimer: () -> Unit = {},
    queueTracks: List<Track> = emptyList(),
    queueEntryIds: List<String> = emptyList(),
    queueIndex: Int = 0,
    onQueueTrackClick: (Int) -> Unit = {},
    onRemoveQueueTrack: (Int) -> Unit = {},
    onRemoveQueueTracks: (Set<Int>) -> Unit = {},
    onMoveQueueTrack: (Int, Int) -> Unit = { _, _ -> },
    onPlayQueueTrackNext: (Int) -> Unit = {},
    onMoveQueueTrackToEnd: (Int) -> Unit = {},
    onMoveQueueTracksToNext: (Set<Int>) -> Unit = {},
    onReshuffleQueueClick: () -> Unit = {},
    isBuildingVibeQueue: Boolean = false,
    onBuildVibeQueueClick: () -> Unit = {},
    onOpenAddToQueueClick: () -> Unit = {},
    onQueueTrackMoreOptions: (Track) -> Unit = {},
    onToggleQueueTrackLike: (Track) -> Unit = {},
    onClearQueueClick: () -> Unit = {},
    snackbarMessage: String? = null,
    snackbarActionLabel: String? = null,
    onSnackbarAction: () -> Unit = {},
    onDismissSnackbar: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = KoiTheme.colors
    var mode by remember { mutableStateOf(NowPlayingMode.PLAYER) }
    var lyricOffsetMs by remember(track.id) { mutableLongStateOf(0L) }
    var showClearQueueDialog by remember { mutableStateOf(false) }

    val reducedMotion = rememberPrefersReducedMotion()
    // Independent continuous lane states & swim clocks: freeze smoothly in place when paused
    var outerOrbitDeg by remember { mutableFloatStateOf(225f) }
    var innerOrbitDeg by remember { mutableFloatStateOf(38f) }
    var outerSwimSec by remember { mutableFloatStateOf(0f) }
    var innerSwimSec by remember { mutableFloatStateOf(2.4f) }
    var recordDeg by remember { mutableFloatStateOf(0f) }
    var pondWaveSec by remember { mutableFloatStateOf(0f) }
    var barSwimSec by remember { mutableFloatStateOf(0f) }

    val outerSpeedMod = remember { KoiVelocityModulator(initialSpeed = 16f, minSpeed = 9f, maxSpeed = 38f) }
    val innerSpeedMod = remember { KoiVelocityModulator(initialSpeed = 22f, minSpeed = 10f, maxSpeed = 42f) }
    val barSpeedMod = remember { KoiVelocityModulator(initialSpeed = 1.0f, minSpeed = 0.55f, maxSpeed = 1.85f) }

    LaunchedEffect(isPlaying, reducedMotion) {
        if (!reducedMotion && isPlaying) {
            var lastNanos = withFrameNanos { it }
            while (true) {
                val nowNanos = withFrameNanos { it }
                val dtSec = ((nowNanos - lastNanos).coerceIn(0L, 100_000_000L)) / 1_000_000_000f
                lastNanos = nowNanos

                val outerDegPerSec = outerSpeedMod.step(dtSec)
                val innerDegPerSec = innerSpeedMod.step(dtSec)
                val barEffort = barSpeedMod.step(dtSec)

                // Outer koi swims clockwise (+), inner koi counter-clockwise (-), vinyl record counter-clockwise (-24 deg/s)
                outerOrbitDeg = (outerOrbitDeg + dtSec * outerDegPerSec) % 360f
                innerOrbitDeg = (innerOrbitDeg - dtSec * innerDegPerSec).let { if (it < 0f) it + 360f else it }
                outerSwimSec += dtSec * (0.60f + (outerDegPerSec / 20f) * 0.90f)
                innerSwimSec += dtSec * (0.60f + (innerDegPerSec / 20f) * 0.90f)

                recordDeg = (recordDeg - dtSec * 24f).let { if (it < 0f) it + 360f else it }
                pondWaveSec += dtSec
                barSwimSec += dtSec * barEffort
            }
        }
    }

    val durationSeconds = track.durationSeconds.toFloat().coerceAtLeast(1f)
    var dragFraction by remember { mutableStateOf<Float?>(null) }
    val currentFraction = (dragFraction ?: (currentPositionSeconds / durationSeconds)).coerceIn(0f, 1f)
    val displayedSeconds = (currentFraction * durationSeconds).coerceIn(0f, durationSeconds)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.surface)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        colors.surfaceContainer.copy(alpha = 0.72f),
                        colors.surface,
                        colors.surface
                    )
                )
            )
            .pointerInput(Unit) {}
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Bar: Close, Mode Switcher (Player | Queue | Lyrics), Add-to-Playlist
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = KoiSpacing.PageMargin, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onCloseClick,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(colors.surfaceContainer)
                        .border(1.dp, colors.outline, CircleShape)
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_chevron_down),
                        contentDescription = "Minimize player",
                        tint = colors.onSurface,
                        modifier = Modifier.size(20.dp)
                    )
                }

                // Segmented Mode Pill
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(colors.surfaceContainer)
                        .border(1.dp, colors.outline, CircleShape)
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    NowPlayingMode.values().forEach { targetMode ->
                        val selected = mode == targetMode
                        Box(
                            modifier = Modifier
                                .defaultMinSize(minHeight = 36.dp)
                                .clip(CircleShape)
                                .background(if (selected) colors.primary else Color.Transparent)
                                .clickable { mode = targetMode }
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = targetMode.label,
                                style = KoiTypeTokens.LabelMd,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) colors.onPrimary else colors.onSurfaceVariant
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onAddToPlaylistClick,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(colors.surfaceContainer)
                        .border(1.dp, colors.outline, CircleShape)
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_plus),
                        contentDescription = "Add to playlist",
                        tint = colors.onSurface,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            val orbitingKois = listOf(
                OrbitingKoiSpec(
                    laneRadiusDp = 123.5f,
                    sizeDp = 26f,
                    angleDeg = innerOrbitDeg,
                    directionSign = -1f,
                    swimTimeSec = innerSwimSec,
                    patternVariant = 0,
                    hiPrimary = Color(0xFFE83322),
                    hiDeep = Color(0xFFA8190E),
                    pearlColor = Color.White
                ),
                OrbitingKoiSpec(
                    laneRadiusDp = 144.5f,
                    sizeDp = 29f,
                    angleDeg = outerOrbitDeg,
                    directionSign = 1f,
                    swimTimeSec = outerSwimSec,
                    patternVariant = 1,
                    hiPrimary = Color(0xFFFFCF33),
                    hiDeep = Color(0xFFE07A0E),
                    pearlColor = Color(0xFFFFFCF0)
                )
            )
            when (mode) {
                NowPlayingMode.PLAYER -> {
                    PlayerMainContent(
                        track = track,
                        isPlaying = isPlaying,
                        orbitingKois = orbitingKois,
                        recordDeg = recordDeg,
                        pondWaveSec = pondWaveSec,
                        barSwimSec = barSwimSec,
                        reducedMotion = reducedMotion,
                        isBuffering = isBuffering,
                        displayedSeconds = displayedSeconds,
                        durationSeconds = durationSeconds,
                        currentFraction = currentFraction,
                        isShuffleActive = isShuffleActive,
                        isRepeatActive = isRepeatActive,
                        isDownloaded = isDownloaded,
                        isDownloading = isDownloading,
                        downloadProgressFraction = downloadProgressFraction,
                        isEightDActive = isEightDActive,
                        eightDLabel = eightDLabel,
                        isEqActive = isEqActive,
                        sleepTimerRemainingSeconds = sleepTimerRemainingSeconds,
                        onScrubFractionChange = { frac -> dragFraction = frac },
                        onScrubCommit = { frac ->
                            onSeek(frac * durationSeconds)
                            dragFraction = null
                        },
                        onPlayPauseClick = onPlayPauseClick,
                        onSkipNextClick = onSkipNextClick,
                        onSkipPrevClick = onSkipPrevClick,
                        onShuffleClick = onShuffleClick,
                        onRepeatClick = onRepeatClick,
                        onToggleLikeClick = onToggleLikeClick,
                        onEqClick = onEqClick,
                        onEightDClick = onEightDClick,
                        onDownloadClick = onDownloadClick,
                        onOpenSleepTimer = onOpenSleepTimer,
                        onOpenLyrics = { mode = NowPlayingMode.LYRICS },
                        modifier = Modifier.weight(1f)
                    )
                }

                NowPlayingMode.QUEUE -> {
                    QueueModeContent(
                        queueTracks = queueTracks,
                        queueEntryIds = queueEntryIds,
                        queueIndex = queueIndex,
                        currentTrackId = track.id,
                        isPlaying = isPlaying,
                        isShuffleActive = isShuffleActive,
                        isBuildingVibeQueue = isBuildingVibeQueue,
                        onShuffleClick = onShuffleClick,
                        onReshuffleClick = onReshuffleQueueClick,
                        onBuildVibeQueueClick = onBuildVibeQueueClick,
                        onPlayPauseClick = onPlayPauseClick,
                        onQueueTrackClick = onQueueTrackClick,
                        onRemoveQueueTrack = onRemoveQueueTrack,
                        onRemoveQueueTracks = onRemoveQueueTracks,
                        onMoveQueueTrack = onMoveQueueTrack,
                        onPlayQueueTrackNext = onPlayQueueTrackNext,
                        onMoveQueueTrackToEnd = onMoveQueueTrackToEnd,
                        onMoveQueueTracksToNext = onMoveQueueTracksToNext,
                        onOpenAddToQueueClick = onOpenAddToQueueClick,
                        onQueueTrackMoreOptions = onQueueTrackMoreOptions,
                        onToggleQueueTrackLike = onToggleQueueTrackLike,
                        onRequestClearQueue = { showClearQueueDialog = true },
                        modifier = Modifier.weight(1f)
                    )
                }

                NowPlayingMode.LYRICS -> {
                    LyricsModeContent(
                        track = track,
                        currentPositionSeconds = currentPositionSeconds,
                        lyricOffsetMs = lyricOffsetMs,
                        isFindingLyrics = isFindingLyrics,
                        onNudgeOffsetMs = { delta -> lyricOffsetMs += delta },
                        onSeekSeconds = onSeek,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = snackbarMessage != null,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = KoiSpacing.PageMargin, vertical = 14.dp)
        ) {
            snackbarMessage?.let { msg ->
                KoiPillSnackbar(
                    message = msg,
                    actionLabel = snackbarActionLabel,
                    onAction = if (snackbarActionLabel != null) onSnackbarAction else null,
                    onDismiss = onDismissSnackbar
                )
            }
        }

        if (showClearQueueDialog) {
            KoiConfirmationDialog(
                title = "Clear listening queue?",
                body = "Removes upcoming songs while keeping your current track playing.",
                keepLabel = "Keep",
                confirmLabel = "Clear queue",
                isDestructive = true,
                onDismiss = { showClearQueueDialog = false },
                onConfirm = {
                    showClearQueueDialog = false
                    onClearQueueClick()
                }
            )
        }
    }
}

@Composable
private fun PlayerMainContent(
    track: Track,
    isPlaying: Boolean,
    orbitingKois: List<OrbitingKoiSpec>,
    recordDeg: Float,
    pondWaveSec: Float,
    barSwimSec: Float,
    reducedMotion: Boolean,
    isBuffering: Boolean,
    displayedSeconds: Float,
    durationSeconds: Float,
    currentFraction: Float,
    isShuffleActive: Boolean,
    isRepeatActive: Boolean,
    isDownloaded: Boolean,
    isDownloading: Boolean,
    downloadProgressFraction: Float,
    isEightDActive: Boolean,
    eightDLabel: String,
    isEqActive: Boolean,
    sleepTimerRemainingSeconds: Int,
    onScrubFractionChange: (Float) -> Unit,
    onScrubCommit: (Float) -> Unit,
    onPlayPauseClick: () -> Unit,
    onSkipNextClick: () -> Unit,
    onSkipPrevClick: () -> Unit,
    onShuffleClick: () -> Unit,
    onRepeatClick: () -> Unit,
    onToggleLikeClick: () -> Unit,
    onEqClick: () -> Unit,
    onEightDClick: () -> Unit,
    onDownloadClick: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onOpenLyrics: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KoiTheme.colors
    val density = LocalDensity.current
    val tonearmAngle by animateFloatAsState(
        targetValue = if (isPlaying) 25f else -4f,
        animationSpec = tween(durationMillis = if (reducedMotion) 0 else 420),
        label = "tonearmAngle"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = KoiSpacing.PageMargin, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Spacer(modifier = Modifier.height(6.dp))

        // Counter-Clockwise Gramophone Record + Dual Independent Koi Lanes (CW Gold Outer, CCW Sanke Inner)
        Box(
            modifier = Modifier.size(312.dp),
            contentAlignment = Alignment.Center
        ) {
            // Outer pond water ripple & two lane track rings
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                drawCircle(
                    color = colors.outline.copy(alpha = 0.50f),
                    radius = 154.5.dp.toPx(),
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.dp.toPx())
                )
                drawCircle(
                    color = colors.subtleGold.copy(alpha = 0.28f),
                    radius = 144.5.dp.toPx(),
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.dp.toPx())
                )
                drawCircle(
                    color = colors.primary.copy(alpha = 0.28f),
                    radius = 123.5.dp.toPx(),
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.dp.toPx())
                )
            }

            val orbitMotionWeight = if (isPlaying && !reducedMotion) 1f else 0f
            orbitingKois.forEach { spec ->
                val laneRadiusPx = with(density) { spec.laneRadiusDp.dp.toPx() }
                val rad = Math.toRadians(spec.angleDeg.toDouble())
                // Nose (+X) must align along +tangent (CW: +90) or -tangent (CCW: -90)
                val headingDeg = spec.angleDeg + spec.directionSign * 90f
                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                x = (laneRadiusPx * cos(rad)).roundToInt(),
                                y = (laneRadiusPx * sin(rad)).roundToInt()
                            )
                        }
                        .size(spec.sizeDp.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        rotate(degrees = headingDeg) {
                            val drawH = size.width * (24f / 28f)
                            drawRealisticTopDownKoi(
                                hiPrimaryColor = spec.hiPrimary,
                                hiDeepColor = spec.hiDeep,
                                width = size.width,
                                height = drawH,
                                top = (size.height - drawH) * 0.5f,
                                pearlColor = spec.pearlColor,
                                outlineColor = Color(0xFF121622),
                                isDarkSurface = colors.isDark,
                                swimTimeSec = spec.swimTimeSec,
                                motionWeight = orbitMotionWeight,
                                patternVariant = spec.patternVariant
                            )
                        }
                    }
                }
            }

            // Gramophone Vinyl Record Disc rotating COUNTER-CLOCKWISE
            Box(
                modifier = Modifier
                    .size(224.dp)
                    .graphicsLayer { rotationZ = recordDeg }
                    .clip(CircleShape)
                    .background(Color(0xFF0E121B))
                    .border(1.5.dp, colors.outline, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                // Vinyl specular reflection + fine concentric record grooves
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val rMax = size.minDimension / 2f
                    drawCircle(
                        brush = Brush.sweepGradient(
                            0.0f to Color.Transparent,
                            0.10f to Color.White.copy(alpha = 0.09f),
                            0.22f to Color.Transparent,
                            0.50f to Color.Transparent,
                            0.60f to Color.White.copy(alpha = 0.09f),
                            0.72f to Color.Transparent,
                            1.0f to Color.Transparent
                        ),
                        radius = rMax * 0.96f,
                        center = Offset(cx, cy)
                    )
                    listOf(0.68f, 0.74f, 0.80f, 0.86f, 0.92f).forEach { factor ->
                        drawCircle(
                            color = Color.White.copy(alpha = 0.10f),
                            radius = rMax * factor,
                            center = Offset(cx, cy),
                            style = Stroke(width = 0.8.dp.toPx())
                        )
                    }
                }

                // Inner Circular Picture-Disc Center Label (spins with record)
                Box(
                    modifier = Modifier
                        .size(138.dp)
                        .clip(CircleShape)
                        .background(colors.surfaceContainerHigh)
                        .border(1.5.dp, colors.subtleGold.copy(alpha = 0.65f), CircleShape),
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

                // Center Gramophone Brass Collar + Spindle Pinhole
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(colors.subtleGold.copy(alpha = 0.9f))
                        .border(1.dp, Color.Black.copy(alpha = 0.4f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(colors.surface)
                    )
                }
            }

            // Delicate Gramophone Tonearm resting onto vinyl edge when playing
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 16.dp, end = 16.dp)
                    .size(width = 64.dp, height = 104.dp)
                    .graphicsLayer {
                        transformOrigin = TransformOrigin(0.75f, 0.14f)
                        rotationZ = tonearmAngle
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val pivot = Offset(size.width * 0.75f, size.height * 0.14f)
                    val elbow = Offset(size.width * 0.62f, size.height * 0.68f)
                    val stylus = Offset(size.width * 0.34f, size.height * 0.88f)
                    val armColor = colors.subtleGold
                    drawCircle(color = colors.outline, radius = 9.dp.toPx(), center = pivot)
                    drawCircle(color = armColor, radius = 5.5.dp.toPx(), center = pivot)
                    drawLine(
                        color = armColor,
                        start = pivot,
                        end = elbow,
                        strokeWidth = 2.6.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = armColor,
                        start = elbow,
                        end = stylus,
                        strokeWidth = 2.4.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawCircle(color = colors.primary, radius = 3.5.dp.toPx(), center = stylus)
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Track Title, Artist & Favorite Heart
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text(
                    text = track.title,
                    style = KoiTypeTokens.HeadlineLg,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = track.artist,
                    style = KoiTypeTokens.BodyLg,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(
                onClick = onToggleLikeClick,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(colors.surfaceContainer)
                    .border(1.dp, colors.outline, CircleShape)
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
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Custom Living Pond Water Body Scrubber with Swimming & Jumping Koi
        KoiPondProgressBar(
            currentFraction = currentFraction,
            displayedSeconds = displayedSeconds,
            durationSeconds = durationSeconds,
            isPlaying = isPlaying,
            pondWaveSec = pondWaveSec,
            koiSwimSec = barSwimSec,
            reducedMotion = reducedMotion,
            onScrubFractionChange = onScrubFractionChange,
            onScrubCommit = onScrubCommit
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Dominant Transport Controls Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onShuffleClick,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_shuffle),
                    contentDescription = "Shuffle",
                    tint = if (isShuffleActive) colors.primary else colors.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }

            IconButton(
                onClick = onSkipPrevClick,
                modifier = Modifier.size(52.dp)
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_skip_back),
                    contentDescription = "Previous track",
                    tint = colors.onSurface,
                    modifier = Modifier.size(26.dp)
                )
            }

            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(colors.primary)
                    .clickable { onPlayPauseClick() },
                contentAlignment = Alignment.Center
            ) {
                if (isBuffering) {
                    CircularProgressIndicator(
                        color = colors.onPrimary,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(24.dp)
                    )
                } else {
                    Icon(
                        painter = painterResource(
                            id = if (isPlaying) R.drawable.ic_pause else R.drawable.ic_play
                        ),
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        tint = colors.onPrimary,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            IconButton(
                onClick = onSkipNextClick,
                modifier = Modifier.size(52.dp)
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_skip_next),
                    contentDescription = "Next track",
                    tint = colors.onSurface,
                    modifier = Modifier.size(26.dp)
                )
            }

            IconButton(
                onClick = onRepeatClick,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_repeat),
                    contentDescription = "Repeat",
                    tint = if (isRepeatActive) colors.primary else colors.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Secondary Quiet-Luxury Action Row (EQ, 8D/16D, Save, Sleep, Lyrics)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SecondaryActionPill(
                label = if (isEqActive) "EQ On" else "EQ",
                isActive = isEqActive,
                onClick = onEqClick,
                modifier = Modifier.weight(1f)
            )
            SecondaryActionPill(
                label = if (isEightDActive) "$eightDLabel On" else "Spatial",
                isActive = isEightDActive,
                onClick = onEightDClick,
                modifier = Modifier.weight(1f)
            )
            SecondaryActionPill(
                label = when {
                    isDownloading -> "${(downloadProgressFraction * 100).toInt()}%"
                    isDownloaded -> "Saved"
                    else -> "Save"
                },
                isActive = isDownloaded || isDownloading,
                onClick = onDownloadClick,
                modifier = Modifier.weight(1f)
            )
            SecondaryActionPill(
                label = if (sleepTimerRemainingSeconds > 0) "${sleepTimerRemainingSeconds / 60}m" else "Timer",
                isActive = sleepTimerRemainingSeconds > 0,
                onClick = onOpenSleepTimer,
                modifier = Modifier.weight(1f)
            )
        }

        // Calm Lyrics Peek Bar at bottom
        if (track.syncedLyrics.isNotEmpty() || track.lyrics.isNotEmpty()) {
            Spacer(modifier = Modifier.height(14.dp))
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = colors.surfaceContainer,
                border = BorderStroke(1.dp, colors.outline),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenLyrics() }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "View synced lyrics",
                        style = KoiTypeTokens.LabelLg,
                        color = colors.onSurface
                    )
                    Text(
                        text = "歌詞",
                        style = KoiTypeTokens.JpAccent,
                        color = colors.subtleGold
                    )
                }
            }
        }
    }
}

@Composable
private fun SecondaryActionPill(
    label: String,
    isActive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KoiTheme.colors
    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 44.dp)
            .clip(CircleShape)
            .background(if (isActive) colors.primary.copy(alpha = 0.14f) else colors.surfaceContainer)
            .border(1.dp, if (isActive) colors.primary else colors.outline, CircleShape)
            .clickable { onClick() }
            .padding(horizontal = 8.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = KoiTypeTokens.LabelMd,
            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
            color = if (isActive) colors.primary else colors.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun LyricsModeContent(
    track: Track,
    currentPositionSeconds: Float,
    lyricOffsetMs: Long,
    isFindingLyrics: Boolean,
    onNudgeOffsetMs: (Long) -> Unit,
    onSeekSeconds: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KoiTheme.colors
    val listState = rememberLazyListState()
    val positionMs = (currentPositionSeconds * 1000f).toLong() + lyricOffsetMs

    val activeSyncedIndex = remember(track.syncedLyrics, positionMs) {
        if (track.syncedLyrics.isEmpty()) -1
        else {
            var match = -1
            for (i in track.syncedLyrics.indices) {
                val t = track.syncedLyrics[i].timeMs ?: Long.MAX_VALUE
                if (t <= positionMs) match = i else break
            }
            match
        }
    }

    LaunchedEffect(activeSyncedIndex) {
        if (activeSyncedIndex >= 0) {
            listState.animateScrollToItem((activeSyncedIndex - 2).coerceAtLeast(0))
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = KoiSpacing.PageMargin, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "歌詞 · 同期",
                    style = KoiTypeTokens.JpAccent,
                    color = colors.subtleGold
                )
                Text(
                    text = if (track.syncedLyrics.isNotEmpty()) "Tap any line to seek" else track.title,
                    style = KoiTypeTokens.LabelMd,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (track.syncedLyrics.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        modifier = Modifier
                            .defaultMinSize(minHeight = 36.dp)
                            .clip(CircleShape)
                            .background(colors.surfaceContainer)
                            .border(1.dp, colors.outline, CircleShape)
                            .clickable { onNudgeOffsetMs(-250L) }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "-0.25s",
                            style = KoiTypeTokens.LabelMd.tabularNums(),
                            color = colors.onSurfaceVariant
                        )
                    }
                    Box(
                        modifier = Modifier
                            .defaultMinSize(minHeight = 36.dp)
                            .clip(CircleShape)
                            .background(colors.surfaceContainer)
                            .border(1.dp, colors.outline, CircleShape)
                            .clickable { onNudgeOffsetMs(250L) }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "+0.25s",
                            style = KoiTypeTokens.LabelMd.tabularNums(),
                            color = colors.onSurfaceVariant
                        )
                    }
                }
            }
        }

        if (isFindingLyrics && track.syncedLyrics.isEmpty() && track.lyrics.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    KoiSwimmingLoader()
                    Text(
                        text = "Fetching lyrics...",
                        style = KoiTypeTokens.BodyMd,
                        color = colors.onSurfaceVariant
                    )
                }
            }
        } else if (track.syncedLyrics.isEmpty() && track.lyrics.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "静寂",
                        style = KoiTypeTokens.JpAccent,
                        color = colors.subtleGold
                    )
                    Text(
                        text = "No lyrics available",
                        style = KoiTypeTokens.HeadlineMd,
                        color = colors.onSurface
                    )
                    Text(
                        text = "Instrumental or unavailable for this pond stream.",
                        style = KoiTypeTokens.BodyMd,
                        color = colors.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else if (track.syncedLyrics.isNotEmpty()) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = KoiSpacing.PageMargin, vertical = 24.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                itemsIndexed(track.syncedLyrics) { idx, line ->
                    val isActive = idx == activeSyncedIndex
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(enabled = line.timeMs != null) {
                                line.timeMs?.let { ms ->
                                    onSeekSeconds(((ms - lyricOffsetMs).coerceAtLeast(0L)) / 1000f)
                                }
                            }
                            .padding(vertical = 4.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isActive) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(colors.primary)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                        }
                        Text(
                            text = line.text.ifBlank { "···" },
                            style = if (isActive) KoiTypeTokens.HeadlineMd else KoiTypeTokens.TitleLg,
                            color = if (isActive) colors.onSurface else colors.onSurfaceVariant.copy(alpha = 0.55f)
                        )
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = KoiSpacing.PageMargin, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                itemsIndexed(track.lyrics) { _, line ->
                    Text(
                        text = line,
                        style = KoiTypeTokens.TitleMd,
                        color = colors.onSurface.copy(alpha = 0.90f)
                    )
                }
            }
        }
    }
}

@Composable
private fun KoiPondProgressBar(
    currentFraction: Float,
    displayedSeconds: Float,
    durationSeconds: Float,
    isPlaying: Boolean,
    pondWaveSec: Float,
    koiSwimSec: Float,
    reducedMotion: Boolean,
    onScrubFractionChange: (Float) -> Unit,
    onScrubCommit: (Float) -> Unit
) {
    val colors = KoiTheme.colors
    val motionWeight by animateFloatAsState(
        targetValue = if (isPlaying && !reducedMotion) 1f else 0f,
        animationSpec = tween(durationMillis = if (reducedMotion) 0 else 420),
        label = "pondWaveMotion"
    )

    Column(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .pointerInput(durationSeconds) {
                    detectTapGestures { offset ->
                        val pad = 6.dp.toPx()
                        val usable = (size.width - pad * 2f).coerceAtLeast(1f)
                        val frac = ((offset.x - pad) / usable).coerceIn(0f, 1f)
                        onScrubCommit(frac)
                    }
                }
                .pointerInput(durationSeconds) {
                    var latestFrac = currentFraction
                    detectDragGestures(
                        onDragStart = { pos ->
                            val pad = 6.dp.toPx()
                            val usable = (size.width - pad * 2f).coerceAtLeast(1f)
                            latestFrac = ((pos.x - pad) / usable).coerceIn(0f, 1f)
                            onScrubFractionChange(latestFrac)
                        },
                        onDragEnd = { onScrubCommit(latestFrac) },
                        onDragCancel = { onScrubCommit(latestFrac) }
                    ) { change, _ ->
                        change.consume()
                        val pad = 6.dp.toPx()
                        val usable = (size.width - pad * 2f).coerceAtLeast(1f)
                        latestFrac = ((change.position.x - pad) / usable).coerceIn(0f, 1f)
                        onScrubFractionChange(latestFrac)
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val padH = 6.dp.toPx()
                val usableW = (size.width - padH * 2f).coerceAtLeast(1f)
                val fishX = padH + usableW * currentFraction.coerceIn(0f, 1f)

                // Slim water body channel (half height: 9.dp total depth) with clear leap space above
                val waterSurfaceY = size.height * 0.66f
                val waterDepth = 7.5.dp.toPx()
                val waterBottomY = waterSurfaceY + waterDepth
                val cornerR = CornerRadius(4.5.dp.toPx(), 4.5.dp.toPx())

                val channelClip = Path().apply {
                    addRoundRect(
                        RoundRect(
                            rect = Rect(
                                left = padH,
                                top = waterSurfaceY - 1.5.dp.toPx(),
                                right = size.width - padH,
                                bottom = waterBottomY
                            ),
                            cornerRadius = cornerR
                        )
                    )
                }

                val waveAmp = (0.4f + motionWeight * 0.85f).dp.toPx()
                fun waveYAt(xPx: Float): Float {
                    val primary = sin(xPx * 0.048f - pondWaveSec * 4.4f) * waveAmp
                    val secondary = sin(xPx * 0.095f + pondWaveSec * 2.3f) * (waveAmp * 0.35f)
                    return waterSurfaceY + primary + secondary
                }

                val waveAreaPath = Path().apply {
                    moveTo(padH, waterBottomY)
                    lineTo(padH, waveYAt(padH))
                    var x = padH + 6f
                    val maxX = size.width - padH
                    while (x < maxX) {
                        lineTo(x, waveYAt(x))
                        x += 6f
                    }
                    lineTo(maxX, waveYAt(maxX))
                    lineTo(maxX, waterBottomY)
                    close()
                }

                val waveCrestPath = Path().apply {
                    moveTo(padH, waveYAt(padH))
                    var x = padH + 6f
                    val maxX = size.width - padH
                    while (x < maxX) {
                        lineTo(x, waveYAt(x))
                        x += 6f
                    }
                    lineTo(maxX, waveYAt(maxX))
                }

                // 1. Water Body Basin & Unplayed Deep Water Background
                drawPath(
                    path = channelClip,
                    color = colors.surfaceContainerHigh.copy(alpha = if (colors.isDark) 0.72f else 0.90f)
                )
                clipPath(channelClip) {
                    drawPath(
                        path = waveAreaPath,
                        color = colors.waterBlue.copy(alpha = if (colors.isDark) 0.22f else 0.30f)
                    )

                    // Played illuminated cool pond-water stream up to fishX (high contrast vs warm red-white-black koi)
                    clipRect(left = padH, top = 0f, right = fishX.coerceAtLeast(padH + 1f), bottom = size.height) {
                        drawPath(
                            path = waveAreaPath,
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    colors.waterBlue.copy(alpha = if (colors.isDark) 0.44f else 0.54f),
                                    colors.aquaticTeal.copy(alpha = if (colors.isDark) 0.82f else 0.78f)
                                ),
                                startX = padH,
                                endX = (size.width - padH)
                            )
                        )
                    }

                    // Trailing water bubbles behind the swimming koi tail
                    val tailBaseX = fishX - 16.dp.toPx()
                    listOf(0.dp to 0.50f, 8.dp to 0.34f, 16.dp to 0.18f).forEachIndexed { idx, (distDp, alpha) ->
                        val bx = (tailBaseX - distDp.toPx() - ((pondWaveSec * 12f) % 6f)).coerceAtLeast(padH + 2.dp.toPx())
                        if (bx < fishX - 8.dp.toPx()) {
                            val by = waveYAt(bx) + (2.0f + idx * 0.8f).dp.toPx()
                            drawCircle(
                                color = colors.moonlightPearl.copy(alpha = alpha * (0.4f + 0.6f * motionWeight)),
                                radius = (1.4f - idx * 0.3f).dp.toPx(),
                                center = Offset(bx, by)
                            )
                        }
                    }
                }

                // 2. Swim vs Breach Jump Kinematics driven by organically varying koiSwimSec
                val cyclePhase = (koiSwimSec % 5.4f) / 5.4f
                val isJumpingPhase = cyclePhase in 0.70f..0.94f && motionWeight > 0.05f
                val jumpU = if (isJumpingPhase) ((cyclePhase - 0.70f) / 0.24f).coerceIn(0f, 1f) else 0f

                val surfaceYAtFish = waveYAt(fishX)
                val swimUndulation = sin(koiSwimSec * 4.4f) * 1.0.dp.toPx() * motionWeight
                val jumpArcPx = sin(PI * jumpU).toFloat() * 15.dp.toPx() * motionWeight

                // When swimming, koi body sits tucked slightly into the slim water stream
                val fishCenterY = surfaceYAtFish + 2.0.dp.toPx() + swimUndulation - jumpArcPx
                val tailSway = sin(koiSwimSec * if (isJumpingPhase) 18f else 11.5f) * 2.2f * motionWeight

                val pitchDeg = if (isJumpingPhase) {
                    // Pitch nose upward at launch, level at peak, nose down cleanly into splashdown
                    (-30f + jumpU * 58f) * motionWeight
                } else {
                    cos(koiSwimSec * 4.4f) * 5.5f * motionWeight
                }

                // 3. Draw High-Contrast Realistic Side-Profile Koi Fish against Cool Aquatic Water
                val koiW = 30.dp.toPx()
                val koiH = 16.dp.toPx()
                rotate(degrees = pitchDeg, pivot = Offset(fishX, fishCenterY)) {
                    drawRealisticSideKoi(
                        hiPrimaryColor = Color(0xFFFF4A22),
                        hiDeepColor = Color(0xFFC21E0E),
                        width = koiW,
                        height = koiH,
                        left = fishX - koiW * 0.5f,
                        top = fishCenterY - koiH * 0.5f,
                        pearlColor = Color.White,
                        outlineColor = Color(0xFF0E121C),
                        isDarkSurface = colors.isDark,
                        swimTimeSec = koiSwimSec,
                        motionWeight = motionWeight,
                        tailSway = tailSway
                    )
                }

                // 4. Subtle Translucent Foreground Water Shimmer & Aqua Wave Crest (preserves koi visibility)
                clipPath(channelClip) {
                    drawPath(
                        path = waveAreaPath,
                        color = colors.waterBlue.copy(alpha = if (colors.isDark) 0.08f else 0.14f)
                    )
                    clipRect(left = padH, top = 0f, right = fishX.coerceAtLeast(padH + 1f), bottom = size.height) {
                        drawPath(
                            path = waveCrestPath,
                            color = colors.aquaticTeal.copy(alpha = 0.92f),
                            style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                    clipRect(left = fishX, top = 0f, right = size.width - padH, bottom = size.height) {
                        drawPath(
                            path = waveCrestPath,
                            color = colors.waterBlue.copy(alpha = 0.65f),
                            style = Stroke(width = 1.2.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                }

                // Subtle Outer Channel Rim
                drawPath(
                    path = channelClip,
                    color = colors.outline.copy(alpha = 0.65f),
                    style = Stroke(width = 1.dp.toPx())
                )

                // 5. Splash Ripples & Water Droplets during Jump Launch & Splashdown
                val splashStrength = when {
                    isJumpingPhase && jumpU < 0.28f -> 1f - (jumpU / 0.28f)
                    isJumpingPhase && jumpU > 0.78f -> (jumpU - 0.78f) / 0.22f
                    cyclePhase > 0.94f && motionWeight > 0.05f -> 1f - ((cyclePhase - 0.94f) / 0.06f)
                    else -> 0f
                }.coerceIn(0f, 1f) * motionWeight

                if (splashStrength > 0.02f) {
                    val rippleExpand = (1f - splashStrength * 0.65f)
                    drawOval(
                        color = colors.waterBlue.copy(alpha = splashStrength * 0.75f),
                        topLeft = Offset(fishX - 15.dp.toPx() * rippleExpand, surfaceYAtFish - 2.dp.toPx()),
                        size = Size(30.dp.toPx() * rippleExpand, 6.dp.toPx()),
                        style = Stroke(width = 1.2.dp.toPx())
                    )
                    listOf(-8f to -7f, -3f to -11f, 4f to -10f, 9f to -6f).forEach { (dxDp, dyDp) ->
                        val spread = 0.5f + (1f - splashStrength) * 0.8f
                        drawCircle(
                            color = colors.waterBlue.copy(alpha = splashStrength * 0.85f),
                            radius = 1.6.dp.toPx(),
                            center = Offset(
                                fishX + dxDp.dp.toPx() * spread,
                                surfaceYAtFish + dyDp.dp.toPx() * splashStrength
                            )
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = formatPlayerTime(displayedSeconds.toInt()),
                style = KoiTypeTokens.LabelMd.tabularNums(),
                color = colors.onSurfaceVariant
            )
            Text(
                text = formatPlayerTime(durationSeconds.toInt()),
                style = KoiTypeTokens.LabelMd.tabularNums(),
                color = colors.onSurfaceVariant
            )
        }
    }
}

private fun formatPlayerTime(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val mins = safe / 60
    val secs = safe % 60
    return "$mins:${secs.toString().padStart(2, '0')}"
}
