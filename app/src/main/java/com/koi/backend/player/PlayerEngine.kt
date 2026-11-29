package com.koi.backend.player

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.net.wifi.WifiManager
import android.os.Build
import android.os.PowerManager
import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.audio.AudioCapabilities
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.koi.KoiApplication
import com.koi.backend.audio.AudioDspConfig
import com.koi.backend.audio.EightDAudioProcessor
import com.koi.backend.db.KoiDatabase
import com.koi.backend.innertube.InnerTubeClient
import com.koi.backend.innertube.SongItem
import com.koi.backend.lyrics.Lyrics
import com.koi.backend.lyrics.LyricsProvider
import com.koi.backend.innertube.AudioQualityTier
import com.koi.backend.innertube.PlaybackStream
import com.koi.backend.innertube.StreamQuality
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.pow

@OptIn(UnstableApi::class)
class PlayerEngine(
    private val context: Context,
    private val innerTube: InnerTubeClient,
    private val lyricsProvider: LyricsProvider,
    private val database: KoiDatabase
) {
    companion object {
        private const val TAG = "PlayerEngine"
    }

    private val coroutineExceptionHandler = CoroutineExceptionHandler { _, throwable ->
        if (throwable !is CancellationException) {
            Log.e(TAG, "Uncaught coroutine exception in PlayerEngine", throwable)
        }
    }

    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob() + coroutineExceptionHandler)

    val eightDAudioProcessor = EightDAudioProcessor()

    private val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
    private val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager

    private val wakeLock: PowerManager.WakeLock? = powerManager?.newWakeLock(
        PowerManager.PARTIAL_WAKE_LOCK,
        "Koi:PlayerWakeLock"
    )?.apply {
        setReferenceCounted(false)
    }

    private val wifiLock: WifiManager.WifiLock? = wifiManager?.createWifiLock(
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            WifiManager.WIFI_MODE_FULL_LOW_LATENCY
        } else {
            @Suppress("DEPRECATION")
            WifiManager.WIFI_MODE_FULL_HIGH_PERF
        },
        "Koi:PlayerWifiLock"
    )?.apply {
        setReferenceCounted(false)
    }

    private val playbackPrefs = context.getSharedPreferences("koi_playback_state", Context.MODE_PRIVATE)
    private val streamingPrefs = context.getSharedPreferences("koi_streaming_prefs", Context.MODE_PRIVATE)
    private val gson = Gson()
    private val queueManager = PlaybackQueueManager()

    private fun savePlaybackState(
        song: SongItem?,
        positionMs: Long,
        snapshot: QueueStateSnapshot = queueManager.state
    ) {
        try {
            playbackPrefs.edit().apply {
                if (song != null) {
                    putString("last_song_json", gson.toJson(song))
                    putLong("last_position_ms", positionMs)
                    putInt("last_queue_index", snapshot.currentIndex)
                    putString("last_queue_json", gson.toJson(snapshot.queue))
                    putBoolean("last_is_shuffle", snapshot.isShuffle)
                    putString("last_unshuffled_queue_json", gson.toJson(snapshot.unshuffledQueue))
                }
                apply()
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to save playback state", e)
        }
    }

    fun restoreLastPlaybackState(): Boolean {
        try {
            val songJson = playbackPrefs.getString("last_song_json", null) ?: return false
            val song = gson.fromJson(songJson, SongItem::class.java) ?: return false
            val posMs = playbackPrefs.getLong("last_position_ms", 0L)
            val queueIndex = playbackPrefs.getInt("last_queue_index", 0)
            val isShuffle = playbackPrefs.getBoolean("last_is_shuffle", false)
            val queueJson = playbackPrefs.getString("last_queue_json", null)
            val listType = object : TypeToken<List<SongItem>>() {}.type
            val queueList: List<SongItem> = if (queueJson != null) {
                try {
                    gson.fromJson(queueJson, listType) ?: listOf(song)
                } catch (e: Exception) {
                    listOf(song)
                }
            } else {
                listOf(song)
            }
            val unshuffledJson = playbackPrefs.getString("last_unshuffled_queue_json", null)
            val unshuffledList: List<SongItem> = if (unshuffledJson != null) {
                try {
                    gson.fromJson(unshuffledJson, listType) ?: queueList
                } catch (e: Exception) {
                    queueList
                }
            } else {
                queueList
            }

            val restored = queueManager.restore(queueList, queueIndex, isShuffle, unshuffledList)
            _currentTrack.value = restored.currentSong ?: song
            _currentPositionMs.value = posMs
            _queue.value = restored.queue
            _queueEntryIds.value = restored.queueEntryIds
            _queueIndex.value = restored.currentIndex
            _isShuffle.value = restored.isShuffle
            val cachedLyrics = database.getCachedLyrics(song.videoId)
            if (cachedLyrics != null) {
                val cleaned = lyricsProvider.cleanLyricLines(cachedLyrics.lines)
                val isAuthenticSync = cachedLyrics.synced && cleaned.any { it.timeMs != null }
                _currentLyrics.value = cachedLyrics.copy(
                    videoId = song.videoId,
                    synced = isAuthenticSync,
                    lines = cleaned
                )
                _isFindingLyrics.value = !isAuthenticSync
            } else {
                _isFindingLyrics.value = true
            }
            Log.d(TAG, "Restored last playback state: ${song.title} at ${posMs}ms (queue size ${queueList.size})")

            lyricsJob?.cancel()
            lyricsJob = scope.launch(Dispatchers.IO) {
                fetchLyrics(song)
            }
            return true
        } catch (e: Exception) {
            Log.w(TAG, "Failed to restore playback state", e)
            return false
        }
    }

    private fun acquireLocks() {
        try {
            if (wakeLock != null && !wakeLock.isHeld) {
                wakeLock.acquire()
            }
            if (wifiLock != null && !wifiLock.isHeld) {
                wifiLock.acquire()
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to acquire wake/wifi lock", e)
        }
    }

    private fun releaseLocks() {
        try {
            if (exoPlayer.playWhenReady || _isBuffering.value || resolveJob?.isActive == true) {
                return
            }
            if (wakeLock?.isHeld == true) {
                wakeLock.release()
            }
            if (wifiLock?.isHeld == true) {
                wifiLock.release()
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to release wake/wifi lock", e)
        }
    }

    val networkCoverageMonitor = NetworkCoverageMonitor(context)

    private fun buildDataSourceFactory(userAgent: String): DataSource.Factory {
        val httpFactory = OkHttpDataSource.Factory(innerTube.streamingOkHttpClient)
            .setUserAgent(userAgent)
            .setTransferListener(networkCoverageMonitor.bandwidthMeter)
        val app = context.applicationContext as? KoiApplication
        val cache = app?.mediaCache
        val upstreamFactory = if (cache != null) {
            CacheDataSource.Factory()
                .setCache(cache)
                .setUpstreamDataSourceFactory(httpFactory)
                .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
        } else {
            httpFactory
        }
        return androidx.media3.datasource.DefaultDataSource.Factory(context, upstreamFactory)
    }

    val exoPlayer: ExoPlayer = run {
        // Support adaptive bitrate selection across Opus & AAC audio streams
        val trackSelector = DefaultTrackSelector(context).apply {
            parameters = buildUponParameters()
                .setPreferredAudioMimeTypes(MimeTypes.AUDIO_OPUS, MimeTypes.AUDIO_AAC)
                .build()
        }

        val renderersFactory = object : DefaultRenderersFactory(context) {
            override fun buildAudioSink(
                context: Context,
                enableFloatOutput: Boolean,
                enableAudioTrackPlaybackParams: Boolean
            ): AudioSink {
                return DefaultAudioSink.Builder(context)
                    .setEnableFloatOutput(enableFloatOutput)
                    .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
                    .setAudioProcessors(arrayOf(eightDAudioProcessor))
                    .build()
            }
        }.setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER)

        // Resilient buffer management: 2.5s initial buffer eliminates tearing and 3.0s rebuffer eliminates stalls
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                /* minBufferMs = */ 60_000,
                /* maxBufferMs = */ 300_000,
                /* bufferForPlaybackMs = */ 2_500,
                /* bufferForPlaybackAfterRebufferMs = */ 3_000
            )
            .setBackBuffer(
                /* backBufferDurationMs = */ 30_000,
                /* retainBackBufferFromKeyframe = */ true
            )
            .setPrioritizeTimeOverSizeThresholds(true)
            .build()

        val defaultDataSourceFactory = buildDataSourceFactory(InnerTubeClient.VISIONOS_USER_AGENT)
        val mediaSourceFactory = DefaultMediaSourceFactory(defaultDataSourceFactory)

        val audioAttributes = AudioAttributes.Builder()
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .setUsage(C.USAGE_MEDIA)
            .build()

        ExoPlayer.Builder(context, renderersFactory)
            .setMediaSourceFactory(mediaSourceFactory)
            .setTrackSelector(trackSelector)
            .setLoadControl(loadControl)
            .setBandwidthMeter(networkCoverageMonitor.bandwidthMeter)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()
    }

    private fun ensurePlaybackServiceStarted() {
        if (PlaybackService.isRunning) return
        try {
            val intent = Intent(context, PlaybackService::class.java)
            context.startService(intent)
        } catch (e: Exception) {
            Log.w(TAG, "Failed to start PlaybackService via startService, trying startForegroundService", e)
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(Intent(context, PlaybackService::class.java))
                }
            } catch (e2: Exception) {
                Log.w(TAG, "Failed to start PlaybackService", e2)
            }
        }
    }

    // State flows
    private val _currentTrack = MutableStateFlow<SongItem?>(null)
    val currentTrack: StateFlow<SongItem?> = _currentTrack.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _isBuffering = MutableStateFlow(false)
    val isBuffering: StateFlow<Boolean> = _isBuffering.asStateFlow()

    private val _currentPositionMs = MutableStateFlow(0L)
    val currentPositionMs: StateFlow<Long> = _currentPositionMs.asStateFlow()

    private val _durationMs = MutableStateFlow(0L)
    val durationMs: StateFlow<Long> = _durationMs.asStateFlow()

    private val _currentLyrics = MutableStateFlow<Lyrics?>(null)
    val currentLyrics: StateFlow<Lyrics?> = _currentLyrics.asStateFlow()

    private val _isFindingLyrics = MutableStateFlow(false)
    val isFindingLyrics: StateFlow<Boolean> = _isFindingLyrics.asStateFlow()

    private val _queue = MutableStateFlow<List<SongItem>>(emptyList())
    val queue: StateFlow<List<SongItem>> = _queue.asStateFlow()

    private val _queueEntryIds = MutableStateFlow<List<String>>(emptyList())
    val queueEntryIds: StateFlow<List<String>> = _queueEntryIds.asStateFlow()

    private val _queueIndex = MutableStateFlow(0)
    val queueIndex: StateFlow<Int> = _queueIndex.asStateFlow()

    private val _isShuffle = MutableStateFlow(false)
    val isShuffle: StateFlow<Boolean> = _isShuffle.asStateFlow()

    private fun syncQueueState(persist: Boolean = true, prefetch: Boolean = false) {
        val snap = queueManager.state
        _queue.value = snap.queue
        _queueEntryIds.value = snap.queueEntryIds
        _queueIndex.value = snap.currentIndex
        _isShuffle.value = snap.isShuffle
        if (persist) {
            _currentTrack.value?.let {
                savePlaybackState(it, _currentPositionMs.value, snap)
            }
        }
        if (prefetch) {
            schedulePrefetchNextTrack()
        }
    }

    private val _isRepeat = MutableStateFlow(false)
    val isRepeat: StateFlow<Boolean> = _isRepeat.asStateFlow()

    private val _preferredStreamingQuality = MutableStateFlow(loadPreferredStreamingQuality())
    val preferredStreamingQuality: StateFlow<StreamQuality> = _preferredStreamingQuality.asStateFlow()

    private val _activeStream = MutableStateFlow<PlaybackStream?>(null)
    val activeStream: StateFlow<PlaybackStream?> = _activeStream.asStateFlow()

    private val _activeQualityTier = MutableStateFlow(AudioQualityTier.HIGH)
    val activeQualityTier: StateFlow<AudioQualityTier> = _activeQualityTier.asStateFlow()

    private val _playbackError = MutableStateFlow<String?>(null)
    val playbackError: StateFlow<String?> = _playbackError.asStateFlow()

    private fun loadPreferredStreamingQuality(): StreamQuality {
        return try {
            val name = streamingPrefs.getString("preferred_quality", StreamQuality.AUTO.name)
            StreamQuality.valueOf(name ?: StreamQuality.AUTO.name)
        } catch (_: Exception) {
            StreamQuality.AUTO
        }
    }

    fun setStreamingQuality(quality: StreamQuality) {
        _preferredStreamingQuality.value = quality
        streamingPrefs.edit().putString("preferred_quality", quality.name).apply()

        // Adapt active track smoothly if running
        val currentStreamObj = _activeStream.value ?: return
        val targetTier = when (quality) {
            StreamQuality.AUTO -> networkCoverageMonitor.getRecommendedQualityTier()
            StreamQuality.HIGH -> AudioQualityTier.HIGH
            StreamQuality.MEDIUM -> AudioQualityTier.MEDIUM
            StreamQuality.LOW -> AudioQualityTier.LOW
            StreamQuality.VERY_LOW -> AudioQualityTier.VERY_LOW
        }
        if (currentStreamObj.qualityTier != targetTier) {
            val candidate = currentStreamObj.getStreamForTier(targetTier)
            if (candidate.itag != currentStreamObj.itag) {
                switchStreamQuality(candidate, if (_currentPositionMs.value > 0) _currentPositionMs.value else exoPlayer.currentPosition)
            }
        }
    }

    private var progressJob: Job? = null
    private var resolveJob: Job? = null
    private var lyricsJob: Job? = null
    private var prefetchJob: Job? = null
    private var recommendationsJob: Job? = null
    private var extendQueueJob: Job? = null
    private var bufferingWatchdogJob: Job? = null
    private var lastSkipTimestamp = 0L

    @Volatile
    private var isAutoRadioQueue: Boolean = false
    @Volatile
    private var activeRadioSeed: SongItem? = null
    @Volatile
    private var activeRadioPlaylistId: String? = null
    @Volatile
    private var activeRadioContinuation: String? = null

    private val _isBuildingVibeQueue = MutableStateFlow(false)
    val isBuildingVibeQueue: StateFlow<Boolean> = _isBuildingVibeQueue.asStateFlow()

    private val rebufferingTimestamps = java.util.ArrayDeque<Long>()

    private fun startBufferingWatchdog() {
        bufferingWatchdogJob?.cancel()
        val now = System.currentTimeMillis()
        rebufferingTimestamps.addLast(now)
        while (rebufferingTimestamps.isNotEmpty() && now - rebufferingTimestamps.first > 20_000L) {
            rebufferingTimestamps.removeFirst()
        }

        // Tearing detection: If 2 or more rebuffering events happen within 20s,
        // it indicates continuous buffer starvation. Immediately fall back to lower bitrate!
        if (rebufferingTimestamps.size >= 2) {
            val fallbackTriggered = tryFallbackToLowerQuality("Frequent rebuffering tearing detected (${rebufferingTimestamps.size}x in 20s)")
            if (fallbackTriggered) {
                rebufferingTimestamps.clear()
                return
            }
        }

        bufferingWatchdogJob = scope.launch {
            // Stage 1: Quick stall watchdog (2.5s)
            delay(2500)
            if (isActive && exoPlayer.playbackState == Player.STATE_BUFFERING && exoPlayer.playWhenReady) {
                val fallbackTriggered = tryFallbackToLowerQuality("Playback stalled in buffering for > 2.5s")
                if (fallbackTriggered) {
                    return@launch
                }
            }

            // Stage 2: Deep stall recovery (6.5s)
            delay(4000)
            if (isActive && exoPlayer.playbackState == Player.STATE_BUFFERING && exoPlayer.playWhenReady) {
                val currentPos = if (_currentPositionMs.value > 0) _currentPositionMs.value else exoPlayer.currentPosition.coerceAtLeast(0L)
                Log.w(TAG, "Playback still stuck in buffering after 6.5s, auto-nudge recovery at ${currentPos}ms...")
                if (currentPos > 0) {
                    exoPlayer.seekTo(currentPos)
                } else {
                    exoPlayer.prepare()
                }
                exoPlayer.play()
            }
        }
    }

    private fun tryFallbackToLowerQuality(reason: String): Boolean {
        val currentStreamObj = _activeStream.value ?: return false
        val currentSong = _currentTrack.value ?: return false

        val fallback = currentStreamObj.getFallbackStream()
        if (fallback != null) {
            val currentPos = if (_currentPositionMs.value > 0) _currentPositionMs.value else exoPlayer.currentPosition.coerceAtLeast(0L)
            Log.i(TAG, "Adaptive Fallback [$reason]: Switching from ${currentStreamObj.bitrate / 1000}kbps to fallback itag ${fallback.itag} (${fallback.bitrate / 1000}kbps, ${fallback.mimeType}) for ${currentSong.title} at ${currentPos}ms")
            switchStreamQuality(fallback, currentPos)
            return true
        }
        return false
    }

    private fun switchStreamQuality(newStream: PlaybackStream, resumePositionMs: Long) {
        val current = _currentTrack.value ?: return
        val highResThumb = InnerTubeClient.getHighResThumbnailUrl(current.thumbnailUrl)
        val metadata = MediaMetadata.Builder()
            .setTitle(current.title)
            .setArtist(current.artists)
            .setAlbumTitle(current.album ?: "")
            .setArtworkUri(highResThumb?.let { Uri.parse(it) } ?: current.thumbnailUrl?.let { Uri.parse(it) })
            .build()

        val mediaItem = MediaItem.Builder()
            .setUri(newStream.streamUrl)
            .setMimeType(newStream.mimeType)
            .setMediaId(current.videoId)
            .setCustomCacheKey("${current.videoId}_${newStream.itag}")
            .setMediaMetadata(metadata)
            .build()

        val dataSourceFactory = buildDataSourceFactory(newStream.userAgent ?: InnerTubeClient.VISIONOS_USER_AGENT)
        val mediaSource = ProgressiveMediaSource.Factory(dataSourceFactory).createMediaSource(mediaItem)

        // Preserve all fallbacks on the new active stream
        val allFallbacks = (newStream.fallbackStreams + (_activeStream.value?.getAllStreams() ?: emptyList()))
            .filter { it.itag != newStream.itag }
            .distinctBy { it.itag }
            .sortedByDescending { it.bitrate }

        _activeStream.value = newStream.copy(fallbackStreams = allFallbacks)
        _activeQualityTier.value = newStream.qualityTier

        exoPlayer.setMediaSource(mediaSource)
        if (resumePositionMs > 500L) {
            exoPlayer.seekTo(resumePositionMs)
        }
        exoPlayer.prepare()
        exoPlayer.play()
    }

    private fun stopBufferingWatchdog() {
        bufferingWatchdogJob?.cancel()
        bufferingWatchdogJob = null
        rebufferingTimestamps.clear()
    }

    init {
        // Clean any expired stream caches and restore last playback state
        scope.launch(Dispatchers.IO) {
            database.cleanExpiredStreams()
        }
        restoreLastPlaybackState()

        exoPlayer.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                _isPlaying.value = playing
                if (playing) {
                    acquireLocks()
                    startProgressPolling()
                    schedulePrefetchNextTrack()
                } else {
                    if (!exoPlayer.playWhenReady && !_isBuffering.value && resolveJob?.isActive != true) {
                        releaseLocks()
                    }
                    stopProgressPolling()
                    _currentTrack.value?.let {
                        savePlaybackState(it, _currentPositionMs.value, queueManager.state)
                    }
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                when (playbackState) {
                    Player.STATE_BUFFERING -> {
                        _isBuffering.value = true
                        acquireLocks()
                        startBufferingWatchdog()
                    }
                    Player.STATE_READY -> {
                        _isBuffering.value = false
                        _playbackError.value = null
                        stopBufferingWatchdog()
                        val readyDur = exoPlayer.duration.coerceAtLeast(0L)
                        _durationMs.value = readyDur
                        val cur = _currentTrack.value
                        if (cur != null && cur.durationSeconds <= 0 && readyDur > 0L) {
                            val durSec = (readyDur / 1000L).toInt()
                            val mins = durSec / 60
                            val secs = durSec % 60
                            val updated = cur.copy(
                                durationSeconds = durSec,
                                duration = cur.duration?.ifBlank { null } ?: String.format("%d:%02d", mins, secs)
                            )
                            _currentTrack.value = updated
                            queueManager.updateSongMetadata(updated)
                            syncQueueState(persist = false, prefetch = false)
                        }
                        if (exoPlayer.isPlaying || exoPlayer.playWhenReady) {
                            acquireLocks()
                        }
                    }
                    Player.STATE_ENDED -> {
                        // Do not auto-skip if a new track is already resolving or repeat-one is on
                        if (resolveJob?.isActive == true || _isRepeat.value) return
                        _isBuffering.value = true
                        stopBufferingWatchdog()
                        acquireLocks()
                        skipNext()
                    }
                    Player.STATE_IDLE -> {
                        stopBufferingWatchdog()
                        if (!exoPlayer.playWhenReady && resolveJob?.isActive != true) {
                            _isBuffering.value = false
                            releaseLocks()
                        }
                    }
                }
            }

            private var errorRetryCount = 0
            private var lastFailedVideoId: String? = null

            override fun onPlayerError(error: PlaybackException) {
                Log.e(TAG, "ExoPlayer error occurred: ${error.errorCodeName} (${error.errorCode})", error)
                _isBuffering.value = false

                // Ignore stale errors from previous track if a new track is already resolving
                if (resolveJob?.isActive == true) {
                    Log.d(TAG, "Ignoring ExoPlayer error because a new track is already resolving")
                    return
                }

                val current = _currentTrack.value ?: return

                // Before attempting expensive re-resolution, try playing lower-bitrate fallback stream
                val fallbackTriggered = tryFallbackToLowerQuality("Auto-recovery on player error ${error.errorCodeName}")
                if (fallbackTriggered) {
                    return
                }

                if (lastFailedVideoId == current.videoId && errorRetryCount >= 2) {
                    Log.w(TAG, "Max auto-recovery retries reached for ${current.title}, advancing to next track")
                    errorRetryCount = 0
                    skipNext()
                    return
                }

                if (lastFailedVideoId != current.videoId) {
                    lastFailedVideoId = current.videoId
                    errorRetryCount = 0
                }
                errorRetryCount++

                val resumePosMs = if (_currentPositionMs.value > 0) _currentPositionMs.value else exoPlayer.currentPosition.coerceAtLeast(0L)
                Log.d(TAG, "Auto-recovering (attempt $errorRetryCount): invalidating stream cache and retrying for ${current.title} at ${resumePosMs}ms...")
                acquireLocks()
                scope.launch {
                    try {
                        withContext(Dispatchers.IO) {
                            database.invalidateStream(current.videoId)
                        }
                        if (!isActive || resolveJob?.isActive == true) return@launch

                        val freshStream = innerTube.resolveStream(current.videoId)
                        if (!isActive || resolveJob?.isActive == true) return@launch

                        if (freshStream != null) {
                            withContext(Dispatchers.IO) {
                                database.cacheStream(freshStream)
                            }
                            Log.d(TAG, "Successfully refreshed stream for ${current.title}, replaying...")
                            val highResThumb = InnerTubeClient.getHighResThumbnailUrl(current.thumbnailUrl)
                            val metadata = MediaMetadata.Builder()
                                .setTitle(current.title)
                                .setArtist(current.artists)
                                .setAlbumTitle(current.album ?: "")
                                .setArtworkUri(highResThumb?.let { Uri.parse(it) } ?: current.thumbnailUrl?.let { Uri.parse(it) })
                                .build()

                            val mediaItem = MediaItem.Builder()
                                .setUri(freshStream.streamUrl)
                                .setMimeType(freshStream.mimeType)
                                .setMediaId(current.videoId)
                                .setCustomCacheKey("${current.videoId}_${freshStream.itag}")
                                .setMediaMetadata(metadata)
                                .build()

                            val dataSourceFactory = buildDataSourceFactory(freshStream.userAgent ?: InnerTubeClient.VISIONOS_USER_AGENT)
                            val mediaSource = ProgressiveMediaSource.Factory(dataSourceFactory)
                                .createMediaSource(mediaItem)

                            exoPlayer.setMediaSource(mediaSource)
                            if (resumePosMs > 1000L) {
                                exoPlayer.seekTo(resumePosMs)
                            }
                            exoPlayer.prepare()
                            exoPlayer.play()
                        } else {
                            Log.e(TAG, "Auto-recovery failed to resolve fresh stream for ${current.title}")
                            if (!exoPlayer.playWhenReady) {
                                releaseLocks()
                            }
                            skipNext()
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Log.e(TAG, "Error during auto-recovery", e)
                    }
                }
            }
        })
    }

    private fun schedulePrefetchNextTrack() {
        prefetchJob?.cancel()
        val q = _queue.value
        if (q.size <= 1) return

        val currentIndex = _queueIndex.value
        val upcomingSongs = mutableListOf<SongItem>()
        for (step in 1..3) {
            val idx = (currentIndex + step) % q.size
            if (idx != currentIndex && idx in q.indices) {
                upcomingSongs.add(q[idx])
            }
        }
        if (upcomingSongs.isEmpty()) return

        prefetchJob = scope.launch(Dispatchers.IO) {
            // Immediately pre-fetch lyrics for upcoming queue items
            for (nextSong in upcomingSongs) {
                if (!isActive) break
                val existingCache = database.getCachedLyrics(nextSong.videoId)
                if (existingCache == null || !existingCache.synced) {
                    try {
                        val hydratedNext = hydrateSongMetadataIfNeeded(nextSong)
                        val preLyrics = lyricsProvider.getLyrics(
                            title = hydratedNext.title,
                            artist = hydratedNext.artists,
                            album = hydratedNext.album,
                            durationSeconds = hydratedNext.durationSeconds,
                            videoId = hydratedNext.videoId
                        )
                        if (preLyrics != null && (existingCache == null || preLyrics.synced)) {
                            val cleaned = lyricsProvider.cleanLyricLines(preLyrics.lines)
                            if (cleaned.isNotEmpty()) {
                                val isAuthenticSync = preLyrics.synced && cleaned.any { it.timeMs != null }
                                val toCache = preLyrics.copy(
                                    videoId = hydratedNext.videoId,
                                    synced = isAuthenticSync,
                                    lines = cleaned
                                )
                                database.cacheLyrics(hydratedNext.videoId, toCache)
                                Log.d(TAG, "Prefetched lyrics for upcoming song: ${hydratedNext.title} (synced=$isAuthenticSync)")
                            }
                        }
                    } catch (e: Exception) {
                        Log.w(TAG, "Failed to prefetch lyrics for ${nextSong.title}", e)
                    }
                }
            }

            delay(2000)
            if (!isActive) return@launch

            val nextSong = upcomingSongs.firstOrNull() ?: return@launch
            val localPath = database.getDownloadedFilePath(nextSong.videoId)
            val isLocalDownloaded = (localPath != null && java.io.File(localPath).exists()) ||
                java.io.File(context.filesDir, "downloads/${nextSong.videoId}.m4a").exists() ||
                java.io.File(context.filesDir, "downloads/${nextSong.videoId}.mp3").exists()
            if (isLocalDownloaded) return@launch

            val cached = database.getCachedStream(nextSong.videoId)
            if (cached != null) return@launch

            Log.d(TAG, "Pre-fetching stream for next track: ${nextSong.title} (${nextSong.videoId})")
            val stream = innerTube.resolveStream(nextSong.videoId, _preferredStreamingQuality.value)
            if (stream != null) {
                database.cacheStream(stream)
                Log.d(TAG, "Pre-fetch complete for ${nextSong.title}")
            }
        }
    }

    fun playTrack(song: SongItem, newQueue: List<SongItem> = emptyList(), startPositionMs: Long = 0L) {
        val isSingleTrackStart = newQueue.size <= 1
        isAutoRadioQueue = isSingleTrackStart
        if (isSingleTrackStart) {
            activeRadioSeed = song
            activeRadioPlaylistId = null
            activeRadioContinuation = null
        } else {
            activeRadioSeed = null
            activeRadioPlaylistId = null
            activeRadioContinuation = null
        }
        val snap = queueManager.playTrack(song, newQueue)
        val targetSong = snap.currentSong ?: song
        syncQueueState(persist = false, prefetch = false)
        startPlaybackOfCurrentEntry(targetSong, startPositionMs)
    }

    /**
     * Plays a track (e.g., tapped from Search) and automatically builds a cohesive
     * radio/vibe queue of similar tracks around it, just like Spotify and YouTube Music.
     */
    fun playWithVibeQueue(
        song: SongItem,
        initialSuggestions: List<SongItem> = emptyList(),
        startPositionMs: Long = 0L
    ) {
        val cleanInitial = initialSuggestions
            .filter { it.videoId != song.videoId }
            .distinctBy { it.videoId }

        isAutoRadioQueue = true
        activeRadioSeed = song
        activeRadioPlaylistId = null
        activeRadioContinuation = null

        val initialQueue = if (cleanInitial.isNotEmpty()) {
            listOf(song) + cleanInitial
        } else {
            listOf(song)
        }
        val snap = queueManager.playTrack(song, initialQueue)
        val targetSong = snap.currentSong ?: song
        syncQueueState(persist = false, prefetch = false)
        startPlaybackOfCurrentEntry(targetSong, startPositionMs)
    }

    /**
     * Rebuilds the upcoming queue around the currently playing track using
     * similar-vibe songs without interrupting current audio playback.
     */
    fun buildVibeQueueForCurrentTrack(
        preFetched: List<SongItem> = emptyList(),
        onComplete: ((Int) -> Unit)? = null
    ) {
        val seed = queueManager.state.currentSong ?: _currentTrack.value ?: return
        isAutoRadioQueue = true
        activeRadioSeed = seed
        activeRadioPlaylistId = null
        activeRadioContinuation = null

        val cleanPrefetched = preFetched
            .filter { it.videoId != seed.videoId }
            .distinctBy { it.videoId }

        if (cleanPrefetched.size >= 12) {
            val count = queueManager.replaceUpcomingWithRecommendations(seed.videoId, cleanPrefetched)
            syncQueueState(persist = true, prefetch = true)
            onComplete?.invoke(count)
            return
        }

        recommendationsJob?.cancel()
        _isBuildingVibeQueue.value = true
        recommendationsJob = scope.launch(Dispatchers.IO) {
            try {
                val vibe = innerTube.getVibeRecommendations(seed, limit = 40)
                val merged = (cleanPrefetched + vibe.tracks)
                    .filter { it.videoId != seed.videoId }
                    .distinctBy { it.videoId }
                activeRadioPlaylistId = vibe.radioPlaylistId
                activeRadioContinuation = vibe.continuation
                withContext(Dispatchers.Main) {
                    val count = queueManager.replaceUpcomingWithRecommendations(seed.videoId, merged)
                    if (count > 0) {
                        syncQueueState(persist = true, prefetch = true)
                    }
                    _isBuildingVibeQueue.value = false
                    onComplete?.invoke(count)
                }
            } catch (e: CancellationException) {
                withContext(Dispatchers.Main) { _isBuildingVibeQueue.value = false }
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Failed to build vibe queue for ${seed.videoId}", e)
                withContext(Dispatchers.Main) {
                    _isBuildingVibeQueue.value = false
                    onComplete?.invoke(0)
                }
            }
        }
    }

    fun playShuffled(songs: List<SongItem>, startPositionMs: Long = 0L) {
        if (songs.isEmpty()) return
        isAutoRadioQueue = songs.size <= 1
        activeRadioSeed = if (isAutoRadioQueue) songs.firstOrNull() else null
        activeRadioPlaylistId = null
        activeRadioContinuation = null
        val snap = queueManager.playShuffled(songs)
        val targetSong = snap.currentSong ?: songs.first()
        syncQueueState(persist = false, prefetch = false)
        startPlaybackOfCurrentEntry(targetSong, startPositionMs)
    }

    fun retryCurrentTrack(startPositionMs: Long = 0L) {
        val targetSong = queueManager.state.currentSong ?: _currentTrack.value ?: return
        syncQueueState(persist = false, prefetch = false)
        startPlaybackOfCurrentEntry(targetSong, startPositionMs)
    }

    private fun startPlaybackOfCurrentEntry(song: SongItem, startPositionMs: Long = 0L) {
        resolveJob?.cancel()
        lyricsJob?.cancel()
        recommendationsJob?.cancel()

        // Immediately pause previous audio without clearing timeline so the notification remains persistent
        try {
            exoPlayer.pause()
        } catch (e: Exception) {
            Log.w(TAG, "Failed to pause exoPlayer in startPlaybackOfCurrentEntry", e)
        }

        val highResThumb = InnerTubeClient.getHighResThumbnailUrl(song.thumbnailUrl)
        val immediateMetadata = MediaMetadata.Builder()
            .setTitle(song.title)
            .setArtist(song.artists)
            .setAlbumTitle(song.album ?: "")
            .setArtworkUri(highResThumb?.let { Uri.parse(it) } ?: song.thumbnailUrl?.let { Uri.parse(it) })
            .build()
        try {
            exoPlayer.setPlaylistMetadata(immediateMetadata)
        } catch (e: Exception) {
            Log.w(TAG, "Failed to set playlist metadata", e)
        }

        acquireLocks()

        // Immediately check local cache synchronously on track start for instant 0ms lyric update
        val cached = database.getCachedLyrics(song.videoId)
        if (cached != null) {
            val cleaned = lyricsProvider.cleanLyricLines(cached.lines)
            val isAuthenticSync = cached.synced && cleaned.any { it.timeMs != null }
            _currentLyrics.value = cached.copy(
                videoId = song.videoId,
                synced = isAuthenticSync,
                lines = cleaned
            )
            _isFindingLyrics.value = !isAuthenticSync
        } else {
            _currentLyrics.value = null
            _isFindingLyrics.value = true
        }

        _currentTrack.value = song
        _currentPositionMs.value = startPositionMs
        _isBuffering.value = true
        _playbackError.value = null

        savePlaybackState(song, startPositionMs, queueManager.state)

        // Hold wake/wifi locks immediately so background execution & network aren't throttled
        acquireLocks()

        // Ensure background playback foreground service is running
        ensurePlaybackServiceStarted()

        // Immediately fetch lyrics and vibe recommendations in parallel (do not wait for stream resolution)
        lyricsJob = scope.launch(Dispatchers.IO) {
            fetchLyrics(song)
        }
        if (queueManager.state.entries.size <= 1 || (isAutoRadioQueue && queueManager.state.entries.size < 20)) {
            recommendationsJob = scope.launch(Dispatchers.IO) {
                fetchQueueRecommendations(song)
            }
        }

        // Record play in history
        scope.launch(Dispatchers.IO) {
            try {
                database.recordPlay(song)
            } catch (e: Exception) {
                Log.w(TAG, "Failed to record play", e)
            }
        }

        // Fetch stream and start playback
        resolveJob = scope.launch {
            try {
                // 0. Check local downloaded file first
                val localPath = withContext(Dispatchers.IO) { database.getDownloadedFilePath(song.videoId) }
                val localFile = when {
                    localPath != null && java.io.File(localPath).exists() -> java.io.File(localPath)
                    java.io.File(context.filesDir, "downloads/${song.videoId}.m4a").exists() -> java.io.File(context.filesDir, "downloads/${song.videoId}.m4a")
                    java.io.File(context.filesDir, "downloads/${song.videoId}.mp3").exists() -> java.io.File(context.filesDir, "downloads/${song.videoId}.mp3")
                    else -> null
                }

                if (localFile != null && localFile.exists() && localFile.length() > 0) {
                    Log.d(TAG, "Playing ${song.title} from local download: ${localFile.absolutePath} at ${startPositionMs}ms")
                    _activeQualityTier.value = AudioQualityTier.HIGH
                    val highResThumb = InnerTubeClient.getHighResThumbnailUrl(song.thumbnailUrl)
                    val metadata = MediaMetadata.Builder()
                        .setTitle(song.title)
                        .setArtist(song.artists)
                        .setAlbumTitle(song.album ?: "")
                        .setArtworkUri(highResThumb?.let { Uri.parse(it) } ?: song.thumbnailUrl?.let { Uri.parse(it) })
                        .build()

                    val mediaItem = MediaItem.Builder()
                        .setUri(Uri.fromFile(localFile))
                        .setMediaId(song.videoId)
                        .setCustomCacheKey("${song.videoId}_local")
                        .setMediaMetadata(metadata)
                        .build()

                    val dataSourceFactory = buildDataSourceFactory(InnerTubeClient.VISIONOS_USER_AGENT)
                    val mediaSource = ProgressiveMediaSource.Factory(dataSourceFactory).createMediaSource(mediaItem)
                    exoPlayer.setMediaSource(mediaSource)
                    if (startPositionMs > 1000L) {
                        exoPlayer.seekTo(startPositionMs)
                    }
                    exoPlayer.prepare()
                    exoPlayer.play()

                    if (isActive) {
                        schedulePrefetchNextTrack()
                    }
                    return@launch
                }

                // 1. Check stream cache first
                var stream = withContext(Dispatchers.IO) {
                    database.getCachedStream(song.videoId)
                }

                // 2. Resolve via InnerTube if not cached
                if (stream == null) {
                    stream = innerTube.resolveStream(song.videoId, _preferredStreamingQuality.value)
                    if (stream != null) {
                        withContext(Dispatchers.IO) {
                            database.cacheStream(stream)
                        }
                    }
                }

                if (!isActive) return@launch

                if (stream != null) {
                    // Determine initial streaming quality tier based on preferences & real-time network coverage
                    val targetTier = when (_preferredStreamingQuality.value) {
                        StreamQuality.AUTO -> networkCoverageMonitor.getRecommendedQualityTier()
                        StreamQuality.HIGH -> AudioQualityTier.HIGH
                        StreamQuality.MEDIUM -> AudioQualityTier.MEDIUM
                        StreamQuality.LOW -> AudioQualityTier.LOW
                        StreamQuality.VERY_LOW -> AudioQualityTier.VERY_LOW
                    }

                    val chosenStream = stream.getStreamForTier(targetTier)
                    val allFallbacks = stream.getAllStreams().filter { it.itag != chosenStream.itag }
                        .distinctBy { it.itag }
                        .sortedByDescending { it.bitrate }

                    val activePkg = chosenStream.copy(fallbackStreams = allFallbacks)
                    _activeStream.value = activePkg
                    _activeQualityTier.value = activePkg.qualityTier

                    Log.d(TAG, "Playing ${song.title} with quality tier ${activePkg.qualityTier} (itag=${activePkg.itag}, ${activePkg.bitrate / 1000}kbps, network=${networkCoverageMonitor.coverageLevel.value.displayName}, fallbacks=${allFallbacks.size})")

                    val highResThumb = InnerTubeClient.getHighResThumbnailUrl(song.thumbnailUrl)
                    val metadata = MediaMetadata.Builder()
                        .setTitle(song.title)
                        .setArtist(song.artists)
                        .setAlbumTitle(song.album ?: "")
                        .setArtworkUri(highResThumb?.let { Uri.parse(it) } ?: song.thumbnailUrl?.let { Uri.parse(it) })
                        .build()

                    val mediaItem = MediaItem.Builder()
                        .setUri(activePkg.streamUrl)
                        .setMimeType(activePkg.mimeType)
                        .setMediaId(song.videoId)
                        .setCustomCacheKey("${song.videoId}_${activePkg.itag}")
                        .setMediaMetadata(metadata)
                        .build()

                    val dataSourceFactory = buildDataSourceFactory(activePkg.userAgent ?: InnerTubeClient.VISIONOS_USER_AGENT)
                    val mediaSource = ProgressiveMediaSource.Factory(dataSourceFactory)
                        .createMediaSource(mediaItem)

                    exoPlayer.setMediaSource(mediaSource)
                    if (startPositionMs > 1000L) {
                        exoPlayer.seekTo(startPositionMs)
                    }
                    exoPlayer.prepare()
                    exoPlayer.play()
                } else {
                    Log.e(TAG, "Failed to resolve stream for ${song.title} (${song.videoId})")
                    _isBuffering.value = false
                    _playbackError.value = "Stream interrupted. Tap to retry."
                    if (!exoPlayer.playWhenReady) {
                        releaseLocks()
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Error resolving/playing stream", e)
                _isBuffering.value = false
                _playbackError.value = "Stream interrupted. Tap to retry."
                if (!exoPlayer.playWhenReady) {
                    releaseLocks()
                }
            }

            if (!isActive) return@launch

            schedulePrefetchNextTrack()
        }
    }

    private suspend fun hydrateSongMetadataIfNeeded(song: SongItem): SongItem {
        val needsArtist = InnerTubeClient.isMissingArtist(song.artists)
        val needsDuration = song.durationSeconds <= 0
        if (!needsArtist && !needsDuration) return song

        val details = try {
            innerTube.getSongDetails(song.videoId)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        } ?: return song

        val resolvedArtist = if (needsArtist && !InnerTubeClient.isMissingArtist(details.artists)) {
            details.artists
        } else {
            song.artists
        }
        val resolvedDurationSec = if (needsDuration && details.durationSeconds > 0) {
            details.durationSeconds
        } else {
            song.durationSeconds
        }
        val resolvedDuration = song.duration?.ifBlank { null } ?: details.duration
        val resolvedAlbum = song.album?.ifBlank { null } ?: details.album
        val resolvedThumb = song.thumbnailUrl?.ifBlank { null } ?: details.thumbnailUrl

        val hydrated = song.copy(
            title = song.title.ifBlank { details.title },
            artists = resolvedArtist,
            album = resolvedAlbum,
            duration = resolvedDuration,
            durationSeconds = resolvedDurationSec,
            thumbnailUrl = resolvedThumb
        )

        if (hydrated != song) {
            database.updateSongMetadata(hydrated)
            withContext(Dispatchers.Main) {
                queueManager.updateSongMetadata(hydrated)
                val cur = _currentTrack.value
                if (cur?.videoId == hydrated.videoId) {
                    _currentTrack.value = hydrated
                    syncQueueState(persist = true, prefetch = false)
                    val highResThumb = InnerTubeClient.getHighResThumbnailUrl(hydrated.thumbnailUrl)
                    val metadata = MediaMetadata.Builder()
                        .setTitle(hydrated.title)
                        .setArtist(hydrated.artists)
                        .setAlbumTitle(hydrated.album ?: "")
                        .setArtworkUri(highResThumb?.let { Uri.parse(it) } ?: hydrated.thumbnailUrl?.let { Uri.parse(it) })
                        .build()
                    try {
                        exoPlayer.setPlaylistMetadata(metadata)
                    } catch (_: Exception) {}
                } else {
                    syncQueueState(persist = false, prefetch = false)
                }
            }
        }
        return hydrated
    }

    private suspend fun fetchLyrics(song: SongItem) {
        try {
            if (!currentCoroutineContext().isActive || _currentTrack.value?.videoId != song.videoId) return

            // Repair missing artist or duration before hitting lyrics providers
            val targetSong = hydrateSongMetadataIfNeeded(song)
            if (!currentCoroutineContext().isActive || _currentTrack.value?.videoId != targetSong.videoId) return

            // 1. Check local cache (short-circuit only when authentic timestamped LRC is already cached)
            val cached = database.getCachedLyrics(targetSong.videoId)
            val cleanedCached = cached?.let { c ->
                val cleaned = lyricsProvider.cleanLyricLines(c.lines)
                val isAuthenticSync = c.synced && cleaned.any { it.timeMs != null }
                c.copy(videoId = targetSong.videoId, synced = isAuthenticSync, lines = cleaned)
            }
            if (cleanedCached != null && cleanedCached.lines.isNotEmpty()) {
                if (currentCoroutineContext().isActive && _currentTrack.value?.videoId == targetSong.videoId) {
                    _currentLyrics.value = cleanedCached
                    if (cleanedCached.synced) {
                        _isFindingLyrics.value = false
                        return
                    }
                }
            }

            _isFindingLyrics.value = true

            // 2. Fetch from high-speed multi-source provider with progressive updates
            val lyrics = lyricsProvider.getLyrics(
                title = targetSong.title,
                artist = targetSong.artists,
                album = targetSong.album,
                durationSeconds = targetSong.durationSeconds,
                videoId = targetSong.videoId,
                onProgressiveLyrics = { progressiveLyrics ->
                    if (scope.isActive && _currentTrack.value?.videoId == targetSong.videoId) {
                        val cleaned = lyricsProvider.cleanLyricLines(progressiveLyrics.lines)
                        if (cleaned.isNotEmpty()) {
                            val isAuthenticSync = progressiveLyrics.synced && cleaned.any { it.timeMs != null }
                            val normalized = progressiveLyrics.copy(
                                videoId = targetSong.videoId,
                                synced = isAuthenticSync,
                                lines = cleaned
                            )
                            if (isAuthenticSync || _currentLyrics.value == null) {
                                _currentLyrics.value = normalized
                                _isFindingLyrics.value = !isAuthenticSync
                            }
                            // Only lock into persistent cache if this is authentic timestamped LRC
                            if (isAuthenticSync) {
                                database.cacheLyrics(targetSong.videoId, normalized)
                            }
                        }
                    }
                }
            )

            if (currentCoroutineContext().isActive && _currentTrack.value?.videoId == targetSong.videoId) {
                if (lyrics != null) {
                    val cleaned = lyricsProvider.cleanLyricLines(lyrics.lines)
                    if (cleaned.isNotEmpty()) {
                        val isAuthenticSync = lyrics.synced && cleaned.any { it.timeMs != null }
                        val resolvedLyrics = lyrics.copy(
                            videoId = targetSong.videoId,
                            synced = isAuthenticSync,
                            lines = cleaned
                        )
                        // Don't downgrade authentic synced lyrics to plain lyrics
                        val currentMem = _currentLyrics.value
                        if (isAuthenticSync || currentMem == null || currentMem.videoId != targetSong.videoId || !currentMem.synced) {
                            _currentLyrics.value = resolvedLyrics
                            if (isAuthenticSync || cleanedCached == null) {
                                database.cacheLyrics(targetSong.videoId, resolvedLyrics)
                            }
                        }
                    }
                }
                _isFindingLyrics.value = false
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Failed to fetch lyrics for ${song.title}", e)
            if (currentCoroutineContext().isActive && _currentTrack.value?.videoId == song.videoId) {
                _isFindingLyrics.value = false
            }
        }
    }

    private suspend fun fetchQueueRecommendations(seed: SongItem) {
        try {
            val currentSize = queueManager.state.entries.size
            val shouldPopulateSingle = currentSize <= 1
            val shouldTopUpRadio = isAutoRadioQueue && currentSize in 2..19
            if (!shouldPopulateSingle && !shouldTopUpRadio) return

            val existingIds = queueManager.state.entries.map { it.song.videoId }.toSet()
            val vibe = innerTube.getVibeRecommendations(
                seed = seed,
                excludeVideoIds = if (shouldTopUpRadio) existingIds else emptySet(),
                limit = 40
            )
            if (vibe.tracks.isNotEmpty()) {
                activeRadioPlaylistId = vibe.radioPlaylistId
                activeRadioContinuation = vibe.continuation
                isAutoRadioQueue = true
                if (activeRadioSeed == null) {
                    activeRadioSeed = seed
                }
                withContext(Dispatchers.Main) {
                    val currentQueue = queueManager.state
                    if (currentQueue.currentSong?.videoId != seed.videoId) return@withContext
                    if (currentQueue.entries.size <= 1) {
                        if (queueManager.populateRecommendations(seed.videoId, vibe.tracks)) {
                            syncQueueState(persist = true, prefetch = true)
                        }
                    } else if (isAutoRadioQueue) {
                        val added = queueManager.addToEnd(vibe.tracks)
                        if (added > 0) {
                            syncQueueState(persist = true, prefetch = true)
                        }
                    }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Failed to fetch recommendations for ${seed.videoId}", e)
        }
    }

    private fun maybeAutoExtendRadioQueue() {
        if (!isAutoRadioQueue) return
        val snap = queueManager.state
        if (snap.entries.isEmpty()) return
        val remaining = snap.entries.size - 1 - snap.currentIndex
        if (remaining > 3 || extendQueueJob?.isActive == true) return

        val seed = activeRadioSeed ?: snap.currentSong ?: return
        val currentOrLast = snap.currentSong ?: seed
        val existingIds = snap.entries.map { it.song.videoId }.toSet()
        val radioPl = activeRadioPlaylistId
        val continuation = activeRadioContinuation

        extendQueueJob = scope.launch(Dispatchers.IO) {
            try {
                val nextBatch = if (!radioPl.isNullOrBlank() && !continuation.isNullOrBlank()) {
                    val paged = innerTube.getMoreRadioTracks(
                        seed = seed,
                        radioPlaylistId = radioPl,
                        continuation = continuation,
                        excludeVideoIds = existingIds,
                        limit = 30
                    )
                    if (paged.tracks.isNotEmpty()) paged
                    else innerTube.getVibeRecommendations(currentOrLast, excludeVideoIds = existingIds, limit = 30)
                } else {
                    innerTube.getVibeRecommendations(currentOrLast, excludeVideoIds = existingIds, limit = 30)
                }

                if (nextBatch.tracks.isNotEmpty()) {
                    if (!nextBatch.continuation.isNullOrBlank()) {
                        activeRadioContinuation = nextBatch.continuation
                    }
                    if (!nextBatch.radioPlaylistId.isNullOrBlank()) {
                        activeRadioPlaylistId = nextBatch.radioPlaylistId
                    }
                    withContext(Dispatchers.Main) {
                        if (!isAutoRadioQueue) return@withContext
                        val added = queueManager.addToEnd(nextBatch.tracks)
                        if (added > 0) {
                            syncQueueState(persist = true, prefetch = true)
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Failed to auto-extend radio queue", e)
            }
        }
    }

    fun togglePlayPause() {
        ensurePlaybackServiceStarted()
        val track = _currentTrack.value ?: _queue.value.firstOrNull()
        val savedPos = _currentPositionMs.value

        if (exoPlayer.playbackState == Player.STATE_IDLE || exoPlayer.mediaItemCount == 0) {
            if (track != null) {
                if (queueManager.state.entries.isEmpty()) {
                    playTrack(track, startPositionMs = savedPos)
                } else {
                    startPlaybackOfCurrentEntry(track, startPositionMs = savedPos)
                }
                return
            }
        }

        if (exoPlayer.playbackState == Player.STATE_ENDED) {
            if (track != null) {
                val dur = _durationMs.value
                val resumePos = if (dur > 0 && savedPos >= dur - 3000L) 0L else savedPos
                if (queueManager.state.entries.isEmpty()) {
                    playTrack(track, startPositionMs = resumePos)
                } else {
                    startPlaybackOfCurrentEntry(track, startPositionMs = resumePos)
                }
                return
            }
        }

        if (exoPlayer.playWhenReady) {
            exoPlayer.pause()
            stopBufferingWatchdog()
            releaseLocks()
            track?.let { savePlaybackState(it, _currentPositionMs.value, queueManager.state) }
        } else {
            acquireLocks()
            // If was stuck in buffering, immediately un-stall the pipeline at current position
            if (exoPlayer.playbackState == Player.STATE_BUFFERING) {
                val pos = if (savedPos > 0) savedPos else exoPlayer.currentPosition
                if (pos > 0) {
                    exoPlayer.seekTo(pos)
                }
            }
            exoPlayer.play()
        }
    }

    fun pause() {
        if (exoPlayer.playWhenReady) {
            exoPlayer.pause()
            stopBufferingWatchdog()
            releaseLocks()
            _currentTrack.value?.let { savePlaybackState(it, _currentPositionMs.value, queueManager.state) }
        }
    }

    fun seekTo(seconds: Float) {
        val posMs = (seconds * 1000).toLong()
        exoPlayer.seekTo(posMs)
        _currentPositionMs.value = posMs
        _currentTrack.value?.let { savePlaybackState(it, posMs, queueManager.state) }
    }

    fun skipNext() {
        val now = System.currentTimeMillis()
        if (now - lastSkipTimestamp < 200L) return
        lastSkipTimestamp = now

        val snap = queueManager.advanceNext() ?: return
        val nextSong = snap.currentSong ?: return
        syncQueueState(persist = false, prefetch = false)
        startPlaybackOfCurrentEntry(nextSong)
        maybeAutoExtendRadioQueue()
    }

    fun skipPrevious() {
        val now = System.currentTimeMillis()
        if (now - lastSkipTimestamp < 200L) return
        lastSkipTimestamp = now

        if (queueManager.state.entries.isEmpty()) return

        // If played more than 3 seconds, replay current song
        if (exoPlayer.currentPosition > 3000) {
            exoPlayer.seekTo(0)
            _currentPositionMs.value = 0L
            return
        }

        val snap = queueManager.movePrevious() ?: return
        val prevSong = snap.currentSong ?: return
        syncQueueState(persist = false, prefetch = false)
        startPlaybackOfCurrentEntry(prevSong)
    }

    fun toggleShuffle() {
        queueManager.toggleShuffle()
        syncQueueState(persist = true, prefetch = true)
    }

    fun reshuffleQueue() {
        queueManager.reshuffleUpcoming()
        syncQueueState(persist = true, prefetch = true)
    }

    fun toggleRepeat() {
        _isRepeat.value = !_isRepeat.value
        exoPlayer.repeatMode = if (_isRepeat.value) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
    }

    fun playQueueIndex(index: Int) {
        val snap = queueManager.selectQueueIndex(index) ?: return
        val targetSong = snap.currentSong ?: return
        syncQueueState(persist = false, prefetch = false)
        startPlaybackOfCurrentEntry(targetSong)
        maybeAutoExtendRadioQueue()
    }

    fun moveQueueItem(fromIndex: Int, toIndex: Int): Boolean {
        val moved = queueManager.moveItem(fromIndex, toIndex)
        if (moved) {
            syncQueueState(persist = true, prefetch = true)
        }
        return moved
    }

    fun moveQueueItemToNext(index: Int): Boolean {
        val moved = queueManager.moveToPlayNext(index)
        if (moved) {
            syncQueueState(persist = true, prefetch = true)
        }
        return moved
    }

    fun moveQueueItemToEnd(index: Int): Boolean {
        val moved = queueManager.moveToEnd(index)
        if (moved) {
            syncQueueState(persist = true, prefetch = true)
        }
        return moved
    }

    fun moveQueueIndicesToNext(indices: Set<Int>): Int {
        val count = queueManager.moveIndicesToPlayNext(indices)
        if (count > 0) {
            syncQueueState(persist = true, prefetch = true)
        }
        return count
    }

    fun removeFromQueue(index: Int): SongItem? {
        val removed = queueManager.removeAt(index)
        if (removed != null) {
            syncQueueState(persist = true, prefetch = true)
        }
        return removed
    }

    fun removeFromQueue(indices: Set<Int>): List<SongItem> {
        val removed = queueManager.removeIndices(indices)
        if (removed.isNotEmpty()) {
            syncQueueState(persist = true, prefetch = true)
        }
        return removed
    }

    fun clearUpcomingQueue(): Int {
        val removedCount = queueManager.clearUpcoming()
        if (removedCount > 0) {
            isAutoRadioQueue = false
            activeRadioContinuation = null
            extendQueueJob?.cancel()
            prefetchJob?.cancel()
            syncQueueState(persist = true, prefetch = false)
        }
        return removedCount
    }

    fun addToQueue(songs: List<SongItem>): Int {
        val addedCount = queueManager.addToEnd(songs)
        if (addedCount > 0) {
            syncQueueState(persist = true, prefetch = true)
        }
        return addedCount
    }

    fun playNext(songs: List<SongItem>): Int {
        val addedCount = queueManager.addPlayNext(songs)
        if (addedCount > 0) {
            syncQueueState(persist = true, prefetch = true)
        }
        return addedCount
    }

    fun undoQueueChange(): Boolean {
        val restored = queueManager.undoLastModification()
        if (restored) {
            syncQueueState(persist = true, prefetch = true)
        }
        return restored
    }

    fun clearPlaybackError() {
        _playbackError.value = null
    }

    private fun startProgressPolling() {
        progressJob?.cancel()
        progressJob = scope.launch {
            var tick = 0
            while (isActive) {
                val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
                _currentPositionMs.value = pos
                if (exoPlayer.duration > 0) {
                    _durationMs.value = exoPlayer.duration
                }
                tick++
                if (tick % 90 == 0) { // Every ~4.5s persist playback state (90 ticks * 50ms)
                    _currentTrack.value?.let {
                        savePlaybackState(it, pos, queueManager.state)
                    }
                }
                delay(50) // 50ms high-resolution polling for tight, frame-accurate lyric sync
            }
        }
    }

    private fun stopProgressPolling() {
        progressJob?.cancel()
        progressJob = null
    }

    fun applyDspConfig(config: AudioDspConfig) {
        eightDAudioProcessor.config = config
        val pitchMultiplier = 2.0.pow(config.pitchSemitones.toDouble() / 12.0).toFloat()
        exoPlayer.playbackParameters = PlaybackParameters(
            config.playbackSpeed,
            if (config.lockPitchWithSpeed) 1.0f else pitchMultiplier
        )
    }

    fun setVolume(volume: Float) {
        exoPlayer.volume = volume.coerceIn(0f, 1f)
    }

    fun release() {
        stopBufferingWatchdog()
        prefetchJob?.cancel()
        lyricsJob?.cancel()
        recommendationsJob?.cancel()
        extendQueueJob?.cancel()
        releaseLocks()
        scope.cancel()
        exoPlayer.release()
    }
}
