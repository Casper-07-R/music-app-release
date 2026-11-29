package com.koi.ui.viewmodel

import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.koi.KoiApplication
import com.koi.backend.audio.*
import com.koi.backend.db.DayPlayStat
import com.koi.backend.db.TopLabelStat
import com.koi.backend.db.TopSongStat
import com.koi.backend.download.*
import com.koi.backend.innertube.*
import com.koi.backend.player.NetworkCoverageLevel
import com.koi.backend.profile.UserProfileManager
import com.koi.backend.share.PlaylistShareCodec
import com.koi.backend.share.QrCodeHelper
import com.koi.backend.update.AppUpdateManager
import com.koi.backend.update.GitHubAsset
import com.koi.backend.update.GitHubRelease
import com.koi.backend.update.UpdateUiState
import com.koi.ui.components.getUpdateTutorialMissions
import com.koi.ui.model.*
import com.koi.ui.theme.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class UsageMetrics(
    val totalPlays: Int = 0,
    val totalLiked: Int = 0,
    val totalPlaylists: Int = 0,
    val cachedStreams: Int = 0,
    val cachedLyrics: Int = 0,
    val downloadedTracksCount: Int = 0,
    val downloadsSizeMb: Float = 0f,
    val estimatedCacheSizeMb: Float = 0f,
    val listeningTimeSeconds: Long = 0L,
    val lifetimeListeningSeconds: Long = 0L,
    val topSongs: List<TopSongStat> = emptyList(),
    val topArtists: List<TopLabelStat> = emptyList(),
    val topPlaylists: List<TopLabelStat> = emptyList(),
    val topGenres: List<TopLabelStat> = emptyList(),
    val dailyPlays7Days: List<DayPlayStat> = emptyList(),
    val listeningHistoryPoints: List<Float> = List(24) { 0.08f },
    val memoryUsedMb: Long = 0L,
    val memoryMaxMb: Long = 0L,
    val audioSessionId: Int = 0
)

data class ActiveDownloadState(
    val isDownloading: Boolean = false,
    val currentItemTitle: String = "",
    val playlistId: String? = null,
    val playlistTitle: String? = null,
    val completedCount: Int = 0,
    val totalCount: Int = 0,
    val progressFraction: Float = 0f
)

data class PlaybackUiState(
    val currentTrack: Track,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val currentPositionSeconds: Float = 0f,
    val isShuffleActive: Boolean = false,
    val isRepeatActive: Boolean = false,
    val isFullScreenPlayerExpanded: Boolean = false,
    val selectedTab: NavigationTab = NavigationTab.HOME,
    val selectedFilter: String = "All",
    val selectedPlaylist: Playlist? = null,
    val isLoadingPlaylist: Boolean = false,
    val quickAccessItems: List<QuickAccessItem> = emptyList(),
    val recentlyPlayed: List<Album> = emptyList(),
    val madeForYou: List<Playlist> = emptyList(),
    val categories: List<GenreCategory> = emptyList(),
    val libraryPlaylists: List<Playlist> = emptyList(),
    val searchQuery: String = "",
    val searchResults: List<Track> = emptyList(),
    val searchFilter: SearchFilterType = SearchFilterType.ALL,
    val comprehensiveSearchResult: ComprehensiveSearchResult = ComprehensiveSearchResult(),
    val artistFilterResults: List<ArtistItem> = emptyList(),
    val playlistFilterResults: List<PlaylistItem> = emptyList(),
    val currentArtistProfile: ArtistProfile? = null,
    val isLoadingArtistProfile: Boolean = false,
    val artistStack: List<String> = emptyList(),
    val followedArtistIds: Set<String> = emptySet(),
    val searchHistory: List<SearchHistoryEntry> = emptyList(),
    val isSearching: Boolean = false,
    val showCreatePlaylistDialog: Boolean = false,
    val trackForPlaylistMenu: Track? = null,
    val isDownloaded: Boolean = false,
    val showEightDStudioSheet: Boolean = false,
    val showProfileSelectorSheet: Boolean = false,
    val isFindingLyrics: Boolean = false,
    val sleepTimerRemainingSeconds: Int = 0,
    val sleepTimerTotalSeconds: Int = 0,
    val lastSleepTimerSeconds: Int = 30 * 60,
    val soundStations: List<SoundStation> = emptyList(),
    val discoveryFeed: List<Track> = emptyList(),
    val showSleepTimerDialog: Boolean = false,
    val showEqualizerSheet: Boolean = false,
    val isEqualizerFromSettings: Boolean = false,
    val selectedEqPreset: String = "Flat",
    val showSettingsScreen: Boolean = false,
    val showDownloadManager: Boolean = false,
    val downloadedSongs: List<Track> = emptyList(),
    val downloadedPlaylists: List<Playlist> = emptyList(),
    val downloadedSongIds: Set<String> = emptySet(),
    val downloadedPlaylistIds: Set<String> = emptySet(),
    val activeDownload: ActiveDownloadState = ActiveDownloadState(),
    val totalDownloadSizeBytes: Long = 0L,
    val showAddSongsSheet: Boolean = false,
    val playlistSearchQuery: String = "",
    val playlistSearchResults: List<Track> = emptyList(),
    val isSearchingForPlaylist: Boolean = false,
    val showEditPlaylistDialog: Boolean = false,
    val playlistToEdit: Playlist? = null,
    val showDownloadOptionsSheet: Boolean = false,
    val downloadOptionsTargetTrack: Track? = null,
    val downloadOptionsTargetPlaylist: Playlist? = null,
    val preferredDownloadFormat: AudioFormat = AudioFormat.M4A,
    val preferredDownloadQuality: AudioQuality = AudioQuality.HIGH,
    val preferredStreamingQuality: StreamQuality = StreamQuality.AUTO,
    val activeStreamingTier: AudioQualityTier = AudioQualityTier.HIGH,
    val showStreamingQualitySheet: Boolean = false,
    val networkCoverageLevel: NetworkCoverageLevel = NetworkCoverageLevel.GOOD,
    val username: String = UserProfileManager.DEFAULT_USERNAME,
    val showInitialUsernameDialog: Boolean = false,
    val showOnboardingTutorial: Boolean = false,
    val onboardingTutorialStep: Int = 0,
    val isUpdateDialogDismissed: Boolean = false,
    val isMiniBarDismissed: Boolean = false,
    val playlistToShareQr: Playlist? = null,
    val showQrScanner: Boolean = false,
    val isImportingPlaylistQr: Boolean = false,
    val themeMode: KoiThemeMode = KoiThemeMode.MIDNIGHT_KOI,
    val koiAccent: KoiAccent = KoiAccent.KOHAKU_ORANGE,
    val queueTracks: List<Track> = emptyList(),
    val queueEntryIds: List<String> = emptyList(),
    val queueIndex: Int = 0,
    val searchSimilarAnchor: Track? = null,
    val searchSimilarTracks: List<Track> = emptyList(),
    val isLoadingSearchSimilar: Boolean = false,
    val queueSuggestedTracks: List<Track> = emptyList(),
    val isLoadingQueueSuggestions: Boolean = false,
    val isBuildingVibeQueue: Boolean = false,
    val showAddToQueueSheet: Boolean = false,
    val queueSearchQuery: String = "",
    val queueSearchResults: List<Track> = emptyList(),
    val isSearchingForQueue: Boolean = false,
    val favoriteTracks: List<Track> = emptyList(),
    val recentTracks: List<Track> = emptyList(),
    val isOnline: Boolean = true,
    val playbackError: String? = null,
    val showFourStepOnboarding: Boolean = false,
    val showSystemStatesScreen: Boolean = false,
    val snackbarMessage: String? = null,
    val snackbarActionLabel: String? = null
)

class PlaybackViewModel : ViewModel() {

    private val app = KoiApplication.instance
    private val playerEngine = app.playerEngine
    private val innerTube = app.innerTube
    private val database = app.database
    private val lyricsProvider = app.lyricsProvider
    private val downloaderEngine = DownloaderEngine(app, innerTube, database)

    private val defaultTrack = Track(
        id = "34Na4j8AVgA",
        title = "Starboy",
        artist = "The Weeknd, Daft Punk",
        album = "Starboy",
        durationSeconds = 230,
        thumbnailUrl = "https://i.ytimg.com/vi/34Na4j8AVgA/hqdefault.jpg",
        coverGradientStart = LotusCyanPrimary,
        coverGradientEnd = RogBlack
    )

    private val defaultCategories = listOf(
        GenreCategory("koi_kohaku", "Kohaku", KoiOrange, "紅白", "Warm acoustic", "Warm acoustic indie ambient"),
        GenreCategory("koi_sanke", "Sanke", KoiOrange, "三色", "Jazz & lo-fi", "Jazz lo-fi chillhop beats"),
        GenreCategory("koi_showa", "Showa", MoonlightPearl, "昭和", "Late night electronic", "Late night electronic downtempo"),
        GenreCategory("koi_asagi", "Asagi", AquaticTeal, "浅黄", "Deep ambient", "Deep ambient sleep meditation"),
        GenreCategory("koi_ogon", "Ogon", SubtleGold, "黄金", "Classical piano", "Classical piano Ryuichi Sakamoto"),
        GenreCategory("koi_bekko", "Bekko", MidnightTertiary, "鼈甲", "Indie folk", "Indie folk acoustic guitar"),
        GenreCategory("cat6", "Pop", KoiOrange, "流行", "Modern vocal", "Top pop hits"),
        GenreCategory("cat7", "Hip-Hop", Vermilion, "韻律", "Beats & flow", "Hip hop beats"),
        GenreCategory("cat12", "Chill", AquaticTeal, "静穏", "Quiet water", "Chill ambient study"),
        GenreCategory("cat15", "Anime", SubtleGold, "物語", "OST & themes", "Anime soundtrack piano")
    )

    private val defaultSoundStations = listOf(
        SoundStation("st_lofi", "Midnight Lo-Fi", "Chill 8D beats & rain ambiance", "LO-FI", "Lofi hip hop beats to relax"),
        SoundStation("st_synth", "Cyber Synthwave", "Retro analog overdrive & spatial depth", "SYNTH", "Synthwave retrowave electronic"),
        SoundStation("st_focus", "Deep Focus 16D", "Binaural frequencies & alpha waves", "FOCUS", "Binaural beats deep focus study"),
        SoundStation("st_radar", "Global Radar", "Hottest charting tracks right now", "TOP HITS", "Today's top hits global trending"),
        SoundStation("st_vocal", "Acoustic & Vocal", "Pristine vocal clarity & acoustic resonance", "VOCAL", "Acoustic vocal masterpieces unplugged"),
        SoundStation("st_nightcore", "Nightcore & Slowed", "Sped-up club edits and slowed reverb", "REMIX", "Nightcore slowed reverb trending")
    )

    private val initialTrack: Track = run {
        val restoredSong = playerEngine.currentTrack.value
        if (restoredSong != null) {
            Track.fromSongItem(
                item = restoredSong,
                isLiked = database.isLiked(restoredSong.videoId)
            )
        } else {
            defaultTrack
        }
    }

    private val appearancePrefs = app.getSharedPreferences("koi_appearance_prefs", Context.MODE_PRIVATE)

    private fun loadSavedThemeMode(): KoiThemeMode {
        val raw = appearancePrefs.getString("theme_mode", KoiThemeMode.MIDNIGHT_KOI.name)
        return try { KoiThemeMode.valueOf(raw ?: KoiThemeMode.MIDNIGHT_KOI.name) } catch (_: Exception) { KoiThemeMode.MIDNIGHT_KOI }
    }

    private fun loadSavedKoiAccent(): KoiAccent {
        val raw = appearancePrefs.getString("koi_accent", KoiAccent.KOHAKU_ORANGE.name)
        return try { KoiAccent.valueOf(raw ?: KoiAccent.KOHAKU_ORANGE.name) } catch (_: Exception) { KoiAccent.KOHAKU_ORANGE }
    }

    private val _uiState = MutableStateFlow(
        run {
            val promptUser = UserProfileManager.shouldPromptInitialUsername(app)
            val showTutorial = UserProfileManager.shouldShowOnboardingTutorial(app)
            PlaybackUiState(
                currentTrack = initialTrack,
                currentPositionSeconds = playerEngine.currentPositionMs.value / 1000f,
                categories = defaultCategories,
                soundStations = defaultSoundStations,
                username = UserProfileManager.getUsername(app),
                showInitialUsernameDialog = promptUser,
                showOnboardingTutorial = showTutorial && !promptUser,
                onboardingTutorialStep = 0,
                themeMode = loadSavedThemeMode(),
                koiAccent = loadSavedKoiAccent()
            )
        }
    )
    val uiState: StateFlow<PlaybackUiState> = _uiState.asStateFlow()

    private val statsPrefs = app.getSharedPreferences("koi_stats_prefs", Context.MODE_PRIVATE)
    private var sessionListeningSeconds: Long = 0L
    private var lifetimeListeningSeconds: Long = statsPrefs.getLong("lifetime_listening_seconds", 0L)
    private val _usageMetrics = MutableStateFlow(UsageMetrics(lifetimeListeningSeconds = lifetimeListeningSeconds))
    val usageMetrics: StateFlow<UsageMetrics> = _usageMetrics.asStateFlow()

    private val prefs = app.getSharedPreferences("koi_dsp_prefs", Context.MODE_PRIVATE)

    private val _dspConfig = MutableStateFlow(
        prefs.getString("last_dsp_config", null)?.let { json ->
            AudioDspConfig.fromJson(json)
        } ?: AudioDspConfig.createConfig(SpatialMode.OFF, AudioProfile.BALANCED)
    )
    val dspConfig: StateFlow<AudioDspConfig> = _dspConfig.asStateFlow()

    val rotationAngleDegrees: StateFlow<Float> = playerEngine.eightDAudioProcessor.rotationAngleDegrees
    val spectrumBands: StateFlow<FloatArray> = playerEngine.eightDAudioProcessor.spectrumBands

    private val _customPresets = MutableStateFlow<Map<String, AudioDspConfig>>(emptyMap())
    val customPresets: StateFlow<Map<String, AudioDspConfig>> = _customPresets.asStateFlow()

    private var sleepTimerJob: Job? = null
    private var searchJob: Job? = null
    private var searchSimilarJob: Job? = null
    private var queueSuggestionsJob: Job? = null
    private var playlistSearchJob: Job? = null
    private var queueSearchJob: Job? = null
    private var pendingSnackbarAction: (() -> Unit)? = null
    private var lastSuggestedVideoId: String? = null
    private val vibeCacheLock = Any()
    private val vibeRecommendationsCache = object : LinkedHashMap<String, List<SongItem>>(24, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, List<SongItem>>?): Boolean = size > 20
    }

    init {
        loadCustomPresets()
        _uiState.update { it.copy(selectedEqPreset = _dspConfig.value.eqPreset) }
        playerEngine.applyDspConfig(_dspConfig.value)
        prefs.edit().putString("last_dsp_config", _dspConfig.value.toJson()).apply()
        loadSearchHistory()
        viewModelScope.launch(Dispatchers.IO) {
            val followed = database.getFollowedArtistIds()
            _uiState.update { it.copy(followedArtistIds = followed) }
        }

        // Collect PlayerEngine states
        viewModelScope.launch {
            playerEngine.currentTrack.collect { song ->
                if (song != null) {
                    val isLiked = database.isLiked(song.videoId)
                    val isDownloaded = database.isDownloaded(song.videoId)
                    val inMemoryLyrics = playerEngine.currentLyrics.value?.takeIf {
                        it.videoId.isEmpty() || it.videoId == song.videoId
                    }
                    val cached = database.getCachedLyrics(song.videoId)?.copy(videoId = song.videoId)
                    val matchingLyrics = inMemoryLyrics ?: cached
                    val cleanedLines = matchingLyrics?.let { lyricsProvider.cleanLyricLines(it.lines) } ?: emptyList()
                    val hasAuthenticSync = matchingLyrics != null &&
                        matchingLyrics.synced &&
                        cleanedLines.any { it.timeMs != null }

                    _uiState.update { state ->
                        val prevSameTrack = state.currentTrack.takeIf { it.id == song.videoId }
                        val finalPlainLines = if (cleanedLines.isNotEmpty()) {
                            cleanedLines.map { it.text }
                        } else {
                            prevSameTrack?.lyrics ?: emptyList()
                        }
                        val finalSyncedLines = if (hasAuthenticSync) {
                            cleanedLines.filter { it.timeMs != null }
                        } else if (cleanedLines.isEmpty() && prevSameTrack != null) {
                            prevSameTrack.syncedLyrics
                        } else {
                            emptyList()
                        }

                        state.copy(
                            currentTrack = Track.fromSongItem(
                                item = song,
                                isLiked = isLiked,
                                isDownloaded = isDownloaded,
                                syncedLyrics = finalSyncedLines
                            ).copy(
                                lyrics = finalPlainLines
                            ),
                            isDownloaded = isDownloaded,
                            isMiniBarDismissed = false
                        )
                    }
                    if (_dspConfig.value.perTrackMemoryEnabled) {
                        val saved = database.getTrackSettings(song.videoId)
                        if (saved != null) {
                            AudioDspConfig.fromJson(saved)?.let { updateDspConfig(it) }
                        }
                    }
                    if (lastSuggestedVideoId != song.videoId || _uiState.value.queueSuggestedTracks.isEmpty()) {
                        lastSuggestedVideoId = song.videoId
                        refreshCurrentTrackVibeSuggestions(song)
                    }
                    refreshUsageMetrics()
                }
            }
        }

        viewModelScope.launch {
            playerEngine.isBuildingVibeQueue.collect { building ->
                _uiState.update { it.copy(isBuildingVibeQueue = building) }
            }
        }

        viewModelScope.launch {
            playerEngine.currentLyrics.collect { lyrics ->
                _uiState.update { state ->
                    val curTrack = state.currentTrack
                    if (lyrics != null && (lyrics.videoId.isEmpty() || lyrics.videoId == curTrack.id)) {
                        val cleanedLines = lyricsProvider.cleanLyricLines(lyrics.lines)
                        val hasAuthenticSync = lyrics.synced && cleanedLines.any { it.timeMs != null }
                        state.copy(
                            currentTrack = curTrack.copy(
                                lyrics = cleanedLines.map { line -> line.text },
                                syncedLyrics = if (hasAuthenticSync) cleanedLines.filter { it.timeMs != null } else emptyList()
                            )
                        )
                    } else if (lyrics == null) {
                        state.copy(
                            currentTrack = curTrack.copy(
                                lyrics = emptyList(),
                                syncedLyrics = emptyList()
                            )
                        )
                    } else {
                        state
                    }
                }
            }
        }

        viewModelScope.launch {
            playerEngine.isPlaying.collect { playing ->
                _uiState.update {
                    if (playing && it.isMiniBarDismissed) {
                        it.copy(isPlaying = playing, isMiniBarDismissed = false)
                    } else {
                        it.copy(isPlaying = playing)
                    }
                }
            }
        }

        viewModelScope.launch {
            playerEngine.isBuffering.collect { buffering ->
                _uiState.update { it.copy(isBuffering = buffering) }
            }
        }

        viewModelScope.launch {
            playerEngine.currentPositionMs.collect { posMs ->
                _uiState.update { it.copy(currentPositionSeconds = posMs / 1000f) }
            }
        }

        viewModelScope.launch {
            playerEngine.durationMs.collect { durMs ->
                if (durMs > 0) {
                    val track = _uiState.value.currentTrack
                    _uiState.update {
                        it.copy(currentTrack = track.copy(durationSeconds = (durMs / 1000).toInt()))
                    }
                }
            }
        }

        viewModelScope.launch {
            playerEngine.isShuffle.collect { shuffle ->
                _uiState.update { it.copy(isShuffleActive = shuffle) }
            }
        }

        viewModelScope.launch {
            playerEngine.isRepeat.collect { repeat ->
                _uiState.update { it.copy(isRepeatActive = repeat) }
            }
        }

        viewModelScope.launch {
            playerEngine.isFindingLyrics.collect { finding ->
                _uiState.update { it.copy(isFindingLyrics = finding) }
            }
        }

        viewModelScope.launch {
            playerEngine.preferredStreamingQuality.collect { q ->
                _uiState.update { it.copy(preferredStreamingQuality = q) }
            }
        }

        viewModelScope.launch {
            playerEngine.activeQualityTier.collect { tier ->
                _uiState.update { it.copy(activeStreamingTier = tier) }
            }
        }

        viewModelScope.launch {
            playerEngine.networkCoverageMonitor.coverageLevel.collect { cov ->
                _uiState.update { it.copy(networkCoverageLevel = cov) }
            }
        }

        viewModelScope.launch {
            playerEngine.networkCoverageMonitor.isOnline.collect { online ->
                _uiState.update { it.copy(isOnline = online) }
            }
        }

        viewModelScope.launch {
            playerEngine.playbackError.collect { err ->
                _uiState.update { it.copy(playbackError = err) }
            }
        }

        viewModelScope.launch {
            combine(
                playerEngine.queue,
                playerEngine.queueEntryIds,
                playerEngine.queueIndex
            ) { q, ids, idx -> Triple(q, ids, idx) }
                .collect { (q, ids, idx) ->
                    val likedIds = withContext(Dispatchers.IO) { database.getLikedVideoIds() }
                    val downloadedIds = withContext(Dispatchers.IO) { database.getAllDownloadedVideoIds() }
                    val mapped = q.map { song ->
                        Track.fromSongItem(
                            item = song,
                            isLiked = song.videoId in likedIds,
                            isDownloaded = song.videoId in downloadedIds
                        )
                    }
                    _uiState.update {
                        it.copy(
                            queueTracks = mapped,
                            queueEntryIds = ids,
                            queueIndex = idx
                        )
                    }
                }
        }

        // Realtime 1-second session + lifetime listening timer & live Profile metrics heartbeat
        viewModelScope.launch {
            var tickCount = 0
            while (isActive) {
                tickCount++
                val isPlaying = _uiState.value.isPlaying
                if (isPlaying) {
                    sessionListeningSeconds++
                    lifetimeListeningSeconds++
                    if (sessionListeningSeconds % 5 == 0L) {
                        statsPrefs.edit().putLong("lifetime_listening_seconds", lifetimeListeningSeconds).apply()
                    }
                }
                _usageMetrics.update { current ->
                    current.copy(
                        listeningTimeSeconds = sessionListeningSeconds,
                        lifetimeListeningSeconds = lifetimeListeningSeconds
                    )
                }
                if (_uiState.value.selectedTab == NavigationTab.PROFILE && tickCount % 2 == 0) {
                    refreshUsageMetrics()
                }
                delay(1000)
            }
        }

        // Load data from InnerTube & Database
        refreshLibrary()
        refreshDownloads()
        loadHomeData()
        refreshUsageMetrics()
        repairSavedSongsWithMissingArtists()

        // Background update check on app launch
        checkForUpdate()
    }

    fun loadHomeData() {
        viewModelScope.launch {
            // InnerTube Home
            val homeResult = innerTube.getHome()
            if (homeResult.sections.isNotEmpty()) {
                val shelves = homeResult.sections.map { section ->
                    Playlist(
                        id = "shelf_${section.title.hashCode()}",
                        title = section.title,
                        description = "Recommended for you",
                        trackCount = section.items.size,
                        thumbnailUrl = section.items.firstOrNull()?.thumbnailUrl,
                        creator = "YouTube Music",
                        tracks = section.items.map { it.toTrack(database.isLiked(it.videoId)) }
                    )
                }

                val allFeedTracks = homeResult.sections
                    .flatMap { it.items }
                    .distinctBy { it.videoId }
                    .take(25)
                    .map { it.toTrack(database.isLiked(it.videoId)) }

                val quickAccess = homeResult.sections.firstOrNull()?.items?.take(6)?.mapIndexed { idx, s ->
                    QuickAccessItem(
                        id = s.videoId,
                        title = s.title,
                        thumbnailUrl = s.thumbnailUrl,
                        isLikedSongs = idx == 0
                    )
                } ?: emptyList()

                _uiState.update {
                    it.copy(
                        madeForYou = shelves,
                        quickAccessItems = if (quickAccess.isNotEmpty()) quickAccess else it.quickAccessItems,
                        discoveryFeed = allFeedTracks,
                        soundStations = defaultSoundStations
                    )
                }
            } else {
                // Fallback default search to populate Home
                val defaultSongs = innerTube.searchSongs("Top Hits 2024")
                if (defaultSongs.isNotEmpty()) {
                    val tracks = defaultSongs.map { it.toTrack(database.isLiked(it.videoId)) }
                    val topShelf = Playlist(
                        id = "shelf_tophits",
                        title = "Today's Top Hits",
                        description = "The hottest tracks right now",
                        trackCount = tracks.size,
                        thumbnailUrl = tracks.firstOrNull()?.thumbnailUrl,
                        creator = "Koi",
                        tracks = tracks
                    )
                    _uiState.update {
                        it.copy(
                            madeForYou = listOf(topShelf),
                            discoveryFeed = tracks,
                            soundStations = defaultSoundStations
                        )
                    }
                }
            }
        }
    }

    fun playStation(station: SoundStation) {
        viewModelScope.launch {
            val songs = innerTube.searchSongs(station.searchQuery)
            if (songs.isNotEmpty()) {
                val tracks = songs.map { it.toTrack(database.isLiked(it.videoId)) }
                val stationPlaylist = Playlist(
                    id = "station_${station.id}",
                    title = station.title,
                    description = station.subtitle,
                    trackCount = tracks.size,
                    thumbnailUrl = tracks.firstOrNull()?.thumbnailUrl,
                    creator = "Koi Station",
                    tracks = tracks
                )
                openPlaylist(stationPlaylist)
                playTrack(tracks.first(), tracks)
            }
        }
    }

    fun openSleepTimerDialog() {
        _uiState.update { it.copy(showSleepTimerDialog = true) }
    }

    fun closeSleepTimerDialog() {
        _uiState.update { it.copy(showSleepTimerDialog = false) }
    }

    fun refreshLibrary() {
        viewModelScope.launch {
            val localPlaylists = database.getAllPlaylists()
            val likedSongs = database.getLikedSongs()

            val likedPlaylist = Playlist(
                id = "liked_songs",
                title = "Liked Songs",
                description = "${likedSongs.size} songs you love",
                trackCount = likedSongs.size,
                isPinned = true,
                isLikedSongs = true,
                thumbnailUrl = likedSongs.firstOrNull()?.thumbnailUrl,
                coverGradientStart = LikedSongsGradientStart,
                coverGradientEnd = LikedSongsGradientEnd,
                creator = "You",
                tracks = likedSongs.map { it.toTrack(isLiked = true) }
            )

            val customPlaylists = localPlaylists.map { info ->
                val tracks = database.getPlaylistTracks(info.id)
                Playlist(
                    id = info.id,
                    title = info.title,
                    description = info.description ?: "${tracks.size} songs",
                    trackCount = tracks.size,
                    thumbnailUrl = info.coverUrl,
                    coverGradientStart = LotusCyanPrimary,
                    coverGradientEnd = RogBlack,
                    creator = "You",
                    tracks = tracks.map { song ->
                        val thumb = song.thumbnailUrl?.ifBlank { null }
                            ?: info.coverUrl?.ifBlank { null }
                            ?: "https://i.ytimg.com/vi/${song.videoId}/hqdefault.jpg"
                        song.copy(thumbnailUrl = thumb).toTrack(database.isLiked(song.videoId))
                    }
                )
            }

            val all = mutableListOf<Playlist>().apply {
                add(likedPlaylist)
                addAll(customPlaylists)
            }

            _uiState.update { state ->
                val updatedSelected = if (state.selectedPlaylist != null) {
                    all.find { it.id == state.selectedPlaylist.id } ?: state.selectedPlaylist
                } else null

                val recent = withContext(Dispatchers.IO) {
                    database.getRecentPlays(10).map { it.toTrack(database.isLiked(it.videoId)) }
                }

                state.copy(
                    libraryPlaylists = all,
                    favoriteTracks = likedPlaylist.tracks,
                    recentTracks = recent,
                    selectedPlaylist = updatedSelected
                )
            }
        }
    }

    // --- PLAYBACK CONTROLS ---

    fun playTrack(track: Track, queue: List<Track> = emptyList(), startPositionMs: Long = 0L) {
        _uiState.update { it.copy(isMiniBarDismissed = false) }
        val songItem = track.toSongItem()
        val queueItems = if (queue.isNotEmpty()) {
            queue.map { it.toSongItem() }
        } else {
            listOf(songItem)
        }
        playerEngine.playTrack(songItem, queueItems, startPositionMs)
    }

    /**
     * Plays a song selected from Search (or Search History) and builds a Spotify/YT-Music
     * style queue of similar songs with a matching vibe instead of queuing keyword search hits.
     */
    fun playSearchedTrack(track: Track, startPositionMs: Long = 0L) {
        _uiState.update { it.copy(isMiniBarDismissed = false) }
        val songItem = track.toSongItem()
        val preFetched = resolveCachedVibeSuggestions(track.id)
        playerEngine.playWithVibeQueue(songItem, preFetched, startPositionMs)
        val shownSearchIds = _uiState.value.searchResults.take(5).map { it.id }.toSet()
        loadSearchSimilarSuggestions(songItem, shownSearchIds)
    }

    /**
     * Builds (or refreshes) the Up Next queue with similar-vibe songs anchored on `seedTrack`
     * without restarting audio if `seedTrack` is already the currently playing track.
     */
    fun buildSimilarVibeQueue(seedTrack: Track = _uiState.value.currentTrack) {
        if (seedTrack.id.isBlank()) return
        _uiState.update { it.copy(isMiniBarDismissed = false) }
        val activeEngineSong = playerEngine.currentTrack.value
        val preFetched = resolveCachedVibeSuggestions(seedTrack.id)
        if (activeEngineSong != null && activeEngineSong.videoId == seedTrack.id) {
            playerEngine.buildVibeQueueForCurrentTrack(preFetched) { addedCount ->
                if (addedCount > 0) {
                    showSnackbar("Queued $addedCount similar vibe tracks")
                } else {
                    showSnackbar("Could not load similar tracks right now")
                }
            }
        } else {
            playerEngine.playWithVibeQueue(seedTrack.toSongItem(), preFetched)
            showSnackbar("Playing \"${seedTrack.title}\" · Building similar vibe queue")
        }
    }

    private fun resolveCachedVibeSuggestions(videoId: String): List<SongItem> {
        val cached = synchronized(vibeCacheLock) { vibeRecommendationsCache[videoId] }
        if (!cached.isNullOrEmpty()) return cached
        val state = _uiState.value
        if (state.searchSimilarAnchor?.id == videoId && state.searchSimilarTracks.isNotEmpty()) {
            return state.searchSimilarTracks.map { it.toSongItem() }
        }
        if (state.currentTrack.id == videoId && state.queueSuggestedTracks.isNotEmpty()) {
            return state.queueSuggestedTracks.map { it.toSongItem() }
        }
        return emptyList()
    }

    private suspend fun fetchVibeSongsCached(seed: SongItem): List<SongItem> {
        if (seed.videoId.isBlank()) return emptyList()
        val existing = synchronized(vibeCacheLock) { vibeRecommendationsCache[seed.videoId] }
        if (!existing.isNullOrEmpty()) return existing

        val result = innerTube.getVibeRecommendations(seed, limit = 36)
        if (result.tracks.isNotEmpty()) {
            synchronized(vibeCacheLock) {
                vibeRecommendationsCache[seed.videoId] = result.tracks
            }
        }
        return result.tracks
    }

    private fun refreshCurrentTrackVibeSuggestions(song: SongItem) {
        if (song.videoId.isBlank()) return
        queueSuggestionsJob?.cancel()

        val cached = synchronized(vibeCacheLock) { vibeRecommendationsCache[song.videoId] }
        if (!cached.isNullOrEmpty()) {
            val mapped = cached.map { it.toTrack(database.isLiked(it.videoId)) }
            _uiState.update { state ->
                val isIdleSearch = state.searchQuery.isBlank()
                state.copy(
                    queueSuggestedTracks = mapped,
                    isLoadingQueueSuggestions = false,
                    searchSimilarAnchor = if (isIdleSearch) state.currentTrack else state.searchSimilarAnchor,
                    searchSimilarTracks = if (isIdleSearch) mapped else state.searchSimilarTracks,
                    isLoadingSearchSimilar = if (isIdleSearch) false else state.isLoadingSearchSimilar
                )
            }
            return
        }

        _uiState.update { state ->
            val isIdleSearch = state.searchQuery.isBlank()
            state.copy(
                isLoadingQueueSuggestions = true,
                searchSimilarAnchor = if (isIdleSearch) state.currentTrack else state.searchSimilarAnchor,
                isLoadingSearchSimilar = if (isIdleSearch) true else state.isLoadingSearchSimilar
            )
        }

        queueSuggestionsJob = viewModelScope.launch {
            val vibeSongs = fetchVibeSongsCached(song)
            val likedIds = withContext(Dispatchers.IO) { database.getLikedVideoIds() }
            val downloadedIds = withContext(Dispatchers.IO) { database.getAllDownloadedVideoIds() }
            val mapped = vibeSongs.map { s ->
                Track.fromSongItem(
                    item = s,
                    isLiked = s.videoId in likedIds,
                    isDownloaded = s.videoId in downloadedIds
                )
            }
            _uiState.update { state ->
                if (state.currentTrack.id != song.videoId) {
                    state
                } else {
                    val isIdleSearch = state.searchQuery.isBlank()
                    state.copy(
                        queueSuggestedTracks = mapped,
                        isLoadingQueueSuggestions = false,
                        searchSimilarAnchor = if (isIdleSearch) state.currentTrack else state.searchSimilarAnchor,
                        searchSimilarTracks = if (isIdleSearch) mapped else state.searchSimilarTracks,
                        isLoadingSearchSimilar = if (isIdleSearch) false else state.isLoadingSearchSimilar
                    )
                }
            }
        }
    }

    private fun loadSearchSimilarSuggestions(anchorSong: SongItem?, shownSearchSongIds: Set<String> = emptySet()) {
        searchSimilarJob?.cancel()
        if (anchorSong == null || anchorSong.videoId.isBlank()) {
            _uiState.update {
                it.copy(
                    searchSimilarAnchor = null,
                    searchSimilarTracks = emptyList(),
                    isLoadingSearchSimilar = false
                )
            }
            return
        }

        val anchorTrack = anchorSong.toTrack(database.isLiked(anchorSong.videoId))
        val cached = synchronized(vibeCacheLock) { vibeRecommendationsCache[anchorSong.videoId] }
        if (!cached.isNullOrEmpty()) {
            val filtered = cached
                .filter { it.videoId !in shownSearchSongIds }
                .ifEmpty { cached }
                .map { it.toTrack(database.isLiked(it.videoId)) }
            _uiState.update {
                it.copy(
                    searchSimilarAnchor = anchorTrack,
                    searchSimilarTracks = filtered,
                    isLoadingSearchSimilar = false
                )
            }
            return
        }

        _uiState.update {
            it.copy(
                searchSimilarAnchor = anchorTrack,
                searchSimilarTracks = emptyList(),
                isLoadingSearchSimilar = true
            )
        }

        searchSimilarJob = viewModelScope.launch {
            val vibeSongs = fetchVibeSongsCached(anchorSong)
            val likedIds = withContext(Dispatchers.IO) { database.getLikedVideoIds() }
            val downloadedIds = withContext(Dispatchers.IO) { database.getAllDownloadedVideoIds() }
            val filtered = vibeSongs
                .filter { it.videoId !in shownSearchSongIds }
                .ifEmpty { vibeSongs }
                .map { s ->
                    Track.fromSongItem(
                        item = s,
                        isLiked = s.videoId in likedIds,
                        isDownloaded = s.videoId in downloadedIds
                    )
                }
            _uiState.update { state ->
                if (state.searchSimilarAnchor?.id == anchorSong.videoId) {
                    state.copy(
                        searchSimilarTracks = filtered,
                        isLoadingSearchSimilar = false
                    )
                } else {
                    state
                }
            }
        }
    }

    fun playShuffled(tracks: List<Track>) {
        if (tracks.isEmpty()) return
        _uiState.update { it.copy(isMiniBarDismissed = false) }
        playerEngine.playShuffled(tracks.map { it.toSongItem() })
    }

    fun togglePlayPause() {
        _uiState.update { it.copy(isMiniBarDismissed = false) }
        if (playerEngine.currentTrack.value == null) {
            playTrack(_uiState.value.currentTrack)
        } else {
            playerEngine.togglePlayPause()
        }
    }

    fun pause() {
        playerEngine.pause()
    }

    fun dismissMiniBar() {
        playerEngine.pause()
        _uiState.update { it.copy(isMiniBarDismissed = true) }
    }

    fun skipNext() {
        _uiState.update { it.copy(isMiniBarDismissed = false) }
        playerEngine.skipNext()
    }

    fun skipPrevious() {
        _uiState.update { it.copy(isMiniBarDismissed = false) }
        playerEngine.skipPrevious()
    }

    fun seekTo(seconds: Float) {
        playerEngine.seekTo(seconds)
    }

    fun toggleLike(targetTrack: Track? = null) {
        val track = targetTrack ?: _uiState.value.currentTrack
        val isNowLiked = database.toggleLike(track.toSongItem())
        _uiState.update { state ->
            val updatedCurrent = if (targetTrack == null || targetTrack.id == state.currentTrack.id) {
                state.currentTrack.copy(isLiked = isNowLiked)
            } else {
                state.currentTrack
            }
            val updatedHistory = state.searchHistory.map { entry ->
                if (entry.track != null && entry.track.id == track.id) {
                    entry.copy(track = entry.track.copy(isLiked = isNowLiked))
                } else {
                    entry
                }
            }
            val updatedSelected = if (state.selectedPlaylist?.isLikedSongs == true) {
                val updatedLikedTracks = database.getLikedSongs().map { it.toTrack(isLiked = true) }
                state.selectedPlaylist.copy(
                    tracks = updatedLikedTracks,
                    trackCount = updatedLikedTracks.size,
                    thumbnailUrl = updatedLikedTracks.firstOrNull()?.thumbnailUrl
                )
            } else if (state.selectedPlaylist != null) {
                val updatedPlaylistTracks = state.selectedPlaylist.tracks.map {
                    if (it.id == track.id) it.copy(isLiked = isNowLiked) else it
                }
                state.selectedPlaylist.copy(tracks = updatedPlaylistTracks)
            } else {
                state.selectedPlaylist
            }
            val updatedQueueTracks = state.queueTracks.map {
                if (it.id == track.id) it.copy(isLiked = isNowLiked) else it
            }
            val updatedSearchSimilar = state.searchSimilarTracks.map {
                if (it.id == track.id) it.copy(isLiked = isNowLiked) else it
            }
            val updatedQueueSuggested = state.queueSuggestedTracks.map {
                if (it.id == track.id) it.copy(isLiked = isNowLiked) else it
            }
            val updatedSearchResults = state.searchResults.map {
                if (it.id == track.id) it.copy(isLiked = isNowLiked) else it
            }
            state.copy(
                currentTrack = updatedCurrent,
                searchHistory = updatedHistory,
                selectedPlaylist = updatedSelected,
                queueTracks = updatedQueueTracks,
                searchSimilarTracks = updatedSearchSimilar,
                queueSuggestedTracks = updatedQueueSuggested,
                searchResults = updatedSearchResults
            )
        }
        refreshLibrary()
    }

    fun toggleShuffle() {
        playerEngine.toggleShuffle()
    }

    fun reshuffleQueue() {
        playerEngine.reshuffleQueue()
        showSnackbar("Reshuffled upcoming queue")
    }

    fun toggleRepeat() {
        playerEngine.toggleRepeat()
    }

    // --- SEARCH & SEARCH HISTORY ---

    fun onSearchQueryChanged(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        searchJob?.cancel()

        if (query.trim().isEmpty()) {
            searchSimilarJob?.cancel()
            val activeSong = playerEngine.currentTrack.value
            val currentUiTrack = _uiState.value.currentTrack
            val currentSuggested = _uiState.value.queueSuggestedTracks
            _uiState.update {
                it.copy(
                    searchResults = emptyList(),
                    comprehensiveSearchResult = ComprehensiveSearchResult(),
                    artistFilterResults = emptyList(),
                    playlistFilterResults = emptyList(),
                    isSearching = false,
                    searchSimilarAnchor = if (activeSong != null) currentUiTrack else null,
                    searchSimilarTracks = if (activeSong != null) currentSuggested else emptyList(),
                    isLoadingSearchSimilar = activeSong != null && currentSuggested.isEmpty() && it.isLoadingQueueSuggestions
                )
            }
            if (activeSong != null && currentSuggested.isEmpty()) {
                refreshCurrentTrackVibeSuggestions(activeSong)
            }
            return
        }

        searchJob = viewModelScope.launch {
            delay(350) // debounce
            _uiState.update { it.copy(isSearching = true) }
            when (_uiState.value.searchFilter) {
                SearchFilterType.ALL -> {
                    val comp = innerTube.searchComprehensive(query)
                    val tracks = comp.songs.map { it.toTrack(database.isLiked(it.videoId)) }
                    _uiState.update {
                        it.copy(
                            comprehensiveSearchResult = comp,
                            searchResults = tracks,
                            isSearching = false
                        )
                    }
                    val anchorSong = comp.topResult?.songItem
                        ?: comp.songs.firstOrNull()
                        ?: playerEngine.currentTrack.value
                    val shownIds = comp.songs.take(5).map { it.videoId }.toSet()
                    loadSearchSimilarSuggestions(anchorSong, shownIds)
                }
                SearchFilterType.SONGS -> {
                    val songs = innerTube.searchSongs(query)
                    val tracks = songs.map { it.toTrack(database.isLiked(it.videoId)) }
                    _uiState.update {
                        it.copy(
                            searchResults = tracks,
                            isSearching = false
                        )
                    }
                    val anchorSong = songs.firstOrNull() ?: playerEngine.currentTrack.value
                    val shownIds = songs.take(8).map { it.videoId }.toSet()
                    loadSearchSimilarSuggestions(anchorSong, shownIds)
                }
                SearchFilterType.ARTISTS -> {
                    val artists = innerTube.searchArtists(query)
                    _uiState.update {
                        it.copy(
                            artistFilterResults = artists,
                            isSearching = false
                        )
                    }
                }
                SearchFilterType.PLAYLISTS -> {
                    val playlists = innerTube.searchPlaylists(query)
                    _uiState.update {
                        it.copy(
                            playlistFilterResults = playlists,
                            isSearching = false
                        )
                    }
                }
            }
        }
    }

    fun setSearchFilter(filter: SearchFilterType) {
        _uiState.update { it.copy(searchFilter = filter) }
        val query = _uiState.value.searchQuery
        if (query.trim().isNotEmpty()) {
            onSearchQueryChanged(query)
        }
    }

    fun openArtistProfile(artistId: String) {
        val currentStack = _uiState.value.artistStack
        _uiState.update {
            it.copy(
                artistStack = currentStack + artistId,
                isLoadingArtistProfile = true,
                showSettingsScreen = false
            )
        }
        viewModelScope.launch {
            val profile = innerTube.getArtistProfile(artistId)
            _uiState.update {
                it.copy(
                    currentArtistProfile = profile,
                    isLoadingArtistProfile = false
                )
            }
        }
    }

    fun popArtistProfile() {
        val currentStack = _uiState.value.artistStack
        if (currentStack.size > 1) {
            val newStack = currentStack.dropLast(1)
            val prevId = newStack.last()
            _uiState.update {
                it.copy(
                    artistStack = newStack,
                    isLoadingArtistProfile = true
                )
            }
            viewModelScope.launch {
                val profile = innerTube.getArtistProfile(prevId)
                _uiState.update {
                    it.copy(
                        currentArtistProfile = profile,
                        isLoadingArtistProfile = false
                    )
                }
            }
        } else {
            _uiState.update {
                it.copy(
                    artistStack = emptyList(),
                    currentArtistProfile = null,
                    isLoadingArtistProfile = false
                )
            }
        }
    }

    fun toggleFollowArtist(artistId: String, name: String = "", thumbnailUrl: String? = null) {
        viewModelScope.launch(Dispatchers.IO) {
            database.toggleFollowArtist(artistId, name, thumbnailUrl)
            val updated = database.getFollowedArtistIds()
            _uiState.update { it.copy(followedArtistIds = updated) }
        }
    }

    fun playArtistTopSongs(songs: List<SongItem>, startIndex: Int = 0) {
        if (songs.isEmpty()) return
        val tracks = songs.map { it.toTrack(database.isLiked(it.videoId)) }
        val startTrack = tracks.getOrElse(startIndex) { tracks.first() }
        playTrack(startTrack, tracks)
    }

    fun playArtistTopSongsShuffled(songs: List<SongItem>) {
        if (songs.isEmpty()) return
        _uiState.update { it.copy(isMiniBarDismissed = false) }
        playerEngine.playShuffled(songs)
    }

    fun openSearchPlaylist(item: PlaylistItem) {
        addPlaylistToSearchHistory(item)
        val isAlbum = item.isAlbum || item.id.startsWith("MPRE")
        val playlist = Playlist(
            id = item.id,
            title = item.title,
            description = item.author ?: "",
            creator = item.author ?: "YouTube Music",
            thumbnailUrl = item.thumbnailUrl,
            isAlbum = isAlbum
        )
        openPlaylist(playlist)
    }

    fun openAlbum(item: ArtistAlbumItem, artistName: String) {
        val playlist = Playlist(
            id = item.id,
            title = item.title,
            description = item.year ?: "",
            creator = artistName,
            thumbnailUrl = item.thumbnailUrl,
            isAlbum = true
        )
        openPlaylist(playlist)
    }

    fun addArtistToSearchHistory(artist: ArtistItem) {
        viewModelScope.launch(Dispatchers.IO) {
            database.saveSearchHistoryArtist(artist)
            loadSearchHistory()
        }
    }

    fun addPlaylistToSearchHistory(playlist: PlaylistItem) {
        viewModelScope.launch(Dispatchers.IO) {
            database.saveSearchHistoryPlaylist(playlist)
            loadSearchHistory()
        }
    }

    fun loadSearchHistory() {
        viewModelScope.launch(Dispatchers.IO) {
            val records = database.getSearchHistory()
            val entries = records.mapNotNull { record ->
                when (record.type) {
                    "TRACK" -> {
                        val songItem = record.songItem ?: return@mapNotNull null
                        SearchHistoryEntry(
                            id = record.id,
                            type = SearchHistoryType.TRACK,
                            track = songItem.toTrack(database.isLiked(songItem.videoId)),
                            timestamp = record.timestamp
                        )
                    }
                    "QUERY" -> {
                        val q = record.queryText ?: return@mapNotNull null
                        SearchHistoryEntry(
                            id = record.id,
                            type = SearchHistoryType.QUERY,
                            query = q,
                            timestamp = record.timestamp
                        )
                    }
                    "ARTIST" -> {
                        val artist = record.artistItem ?: return@mapNotNull null
                        SearchHistoryEntry(
                            id = record.id,
                            type = SearchHistoryType.ARTIST,
                            artist = artist,
                            timestamp = record.timestamp
                        )
                    }
                    "PLAYLIST" -> {
                        val playlist = record.playlistItem ?: return@mapNotNull null
                        SearchHistoryEntry(
                            id = record.id,
                            type = SearchHistoryType.PLAYLIST,
                            playlist = playlist,
                            timestamp = record.timestamp
                        )
                    }
                    else -> null
                }
            }
            _uiState.update { it.copy(searchHistory = entries) }
        }
    }

    fun addTrackToSearchHistory(track: Track) {
        viewModelScope.launch(Dispatchers.IO) {
            database.saveSearchHistoryTrack(track.toSongItem())
            loadSearchHistory()
        }
    }

    fun addQueryToSearchHistory(query: String) {
        if (query.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            database.saveSearchHistoryQuery(query)
            loadSearchHistory()
        }
    }

    fun removeSearchHistoryItem(id: String) {
        viewModelScope.launch(Dispatchers.IO) {
            database.removeSearchHistoryItem(id)
            loadSearchHistory()
        }
    }

    fun clearSearchHistory() {
        viewModelScope.launch(Dispatchers.IO) {
            database.clearSearchHistory()
            _uiState.update { it.copy(searchHistory = emptyList()) }
        }
    }

    // --- USER PROFILE & ONBOARDING ---

    fun submitInitialUsername(username: String) {
        val cleanName = username.trim()
        val finalName = if (cleanName.isNotBlank()) cleanName else UserProfileManager.DEFAULT_USERNAME
        UserProfileManager.saveUsername(app, finalName)
        val shouldShowTutorial = UserProfileManager.shouldShowOnboardingTutorial(app)
        _uiState.update {
            it.copy(
                username = finalName,
                showInitialUsernameDialog = false,
                showOnboardingTutorial = shouldShowTutorial,
                onboardingTutorialStep = 0,
                selectedTab = if (shouldShowTutorial) NavigationTab.HOME else it.selectedTab
            )
        }
    }

    fun skipInitialUsername() {
        UserProfileManager.markPromptCompleted(app)
        val shouldShowTutorial = UserProfileManager.shouldShowOnboardingTutorial(app)
        _uiState.update {
            it.copy(
                showInitialUsernameDialog = false,
                showOnboardingTutorial = shouldShowTutorial,
                onboardingTutorialStep = 0,
                selectedTab = if (shouldShowTutorial) NavigationTab.HOME else it.selectedTab
            )
        }
    }

    fun nextTutorialStep() {
        val missions = getUpdateTutorialMissions()
        val nextStep = _uiState.value.onboardingTutorialStep + 1
        if (nextStep < missions.size) {
            val targetTab = missions[nextStep].tab
            _uiState.update {
                it.copy(
                    onboardingTutorialStep = nextStep,
                    selectedTab = targetTab,
                    selectedPlaylist = null,
                    showSettingsScreen = false,
                    showDownloadManager = false,
                    isMiniBarDismissed = false
                )
            }
            if (targetTab == NavigationTab.PROFILE) {
                refreshUsageMetrics()
            }
        } else if (nextStep == missions.size) {
            _uiState.update { it.copy(onboardingTutorialStep = nextStep) }
        } else {
            completeOnboardingTutorial()
        }
    }

    fun completeOnboardingTutorial() {
        UserProfileManager.markTutorialCompleted(app)
        _uiState.update {
            it.copy(
                showOnboardingTutorial = false,
                onboardingTutorialStep = 0,
                selectedTab = NavigationTab.HOME
            )
        }
    }

    fun startOnboardingTutorial() {
        val firstTab = getUpdateTutorialMissions().firstOrNull()?.tab ?: NavigationTab.HOME
        _uiState.update {
            it.copy(
                showOnboardingTutorial = true,
                onboardingTutorialStep = 0,
                selectedTab = firstTab,
                showSettingsScreen = false,
                isFullScreenPlayerExpanded = false,
                selectedPlaylist = null,
                showDownloadManager = false,
                showSleepTimerDialog = false,
                showEqualizerSheet = false,
                showEightDStudioSheet = false,
                showProfileSelectorSheet = false,
                showAddSongsSheet = false,
                showAddToQueueSheet = false,
                showSystemStatesScreen = false,
                showFourStepOnboarding = false,
                isMiniBarDismissed = false
            )
        }
    }

    fun updateUsername(newUsername: String) {
        val cleanName = newUsername.trim()
        if (cleanName.isNotBlank()) {
            UserProfileManager.saveUsername(app, cleanName)
            _uiState.update {
                it.copy(username = cleanName)
            }
        }
    }

    // --- PLAYLIST MANAGEMENT ---

    fun openCreatePlaylistDialog() {
        _uiState.update { it.copy(showCreatePlaylistDialog = true) }
    }

    fun closeCreatePlaylistDialog() {
        _uiState.update { it.copy(showCreatePlaylistDialog = false) }
    }

    fun createPlaylist(title: String) {
        if (title.isBlank()) return
        database.createPlaylist(title.trim())
        closeCreatePlaylistDialog()
        refreshLibrary()
    }

    fun deletePlaylist(playlistId: String) {
        database.deletePlaylist(playlistId)
        if (_uiState.value.selectedPlaylist?.id == playlistId) {
            closePlaylist()
        }
        refreshLibrary()
    }

    fun openAddToPlaylistDialog(track: Track) {
        _uiState.update { it.copy(trackForPlaylistMenu = track) }
    }

    fun closeAddToPlaylistDialog() {
        _uiState.update { it.copy(trackForPlaylistMenu = null) }
    }

    fun addTrackToPlaylist(playlistId: String, track: Track) {
        viewModelScope.launch(Dispatchers.IO) {
            database.addTrackToPlaylist(playlistId, track.toSongItem())
            withContext(Dispatchers.Main) {
                closeAddToPlaylistDialog()
                Toast.makeText(app, "Added \"${track.title}\" to playlist", Toast.LENGTH_SHORT).show()
            }
            refreshLibrary()
            val currentSelected = _uiState.value.selectedPlaylist
            if (currentSelected?.id == playlistId) {
                val updatedTracks = database.getPlaylistTracks(playlistId).map { it.toTrack(database.isLiked(it.videoId)) }
                val localInfo = database.getPlaylistInfo(playlistId)
                _uiState.update {
                    it.copy(
                        selectedPlaylist = it.selectedPlaylist?.let { pl ->
                            pl.copy(
                                title = localInfo?.title ?: pl.title,
                                description = localInfo?.description ?: pl.description,
                                thumbnailUrl = localInfo?.coverUrl ?: pl.thumbnailUrl ?: track.thumbnailUrl,
                                tracks = updatedTracks,
                                trackCount = updatedTracks.size
                            )
                        }
                    )
                }
            }
        }
    }

    fun createPlaylistAndAddTrack(title: String, track: Track) {
        val trimmed = title.trim()
        if (trimmed.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val playlistId = database.createPlaylist(trimmed)
            database.addTrackToPlaylist(playlistId, track.toSongItem())
            withContext(Dispatchers.Main) {
                closeAddToPlaylistDialog()
                Toast.makeText(app, "Created playlist \"$trimmed\" and added song", Toast.LENGTH_SHORT).show()
            }
            refreshLibrary()
        }
    }

    fun removeTrackFromPlaylist(playlistId: String, track: Track) {
        viewModelScope.launch(Dispatchers.IO) {
            val isLiked = playlistId == "liked_songs" || _uiState.value.selectedPlaylist?.isLikedSongs == true
            if (isLiked) {
                database.removeLikedSongs(setOf(track.id))
            } else {
                database.removeTrackFromPlaylist(playlistId, track.id)
            }
            withContext(Dispatchers.Main) {
                Toast.makeText(app, "Removed from playlist", Toast.LENGTH_SHORT).show()
            }
            refreshLibrary()
            val currentSelected = _uiState.value.selectedPlaylist
            if (currentSelected?.id == playlistId) {
                val updatedTracks = if (isLiked) {
                    database.getLikedSongs().map { it.toTrack(isLiked = true) }
                } else {
                    database.getPlaylistTracks(playlistId).map { it.toTrack(database.isLiked(it.videoId)) }
                }
                _uiState.update {
                    it.copy(
                        selectedPlaylist = it.selectedPlaylist?.copy(
                            tracks = updatedTracks,
                            trackCount = updatedTracks.size
                        )
                    )
                }
            }
        }
    }

    fun removeTracksFromPlaylist(playlistId: String, trackIds: Set<String>) {
        if (trackIds.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            val isLiked = playlistId == "liked_songs" || _uiState.value.selectedPlaylist?.isLikedSongs == true
            if (isLiked) {
                database.removeLikedSongs(trackIds)
            } else {
                database.removeTracksFromPlaylist(playlistId, trackIds)
            }
            refreshLibrary()
            val currentSelected = _uiState.value.selectedPlaylist
            if (currentSelected?.id == playlistId) {
                val updatedTracks = if (isLiked) {
                    database.getLikedSongs().map { it.toTrack(isLiked = true) }
                } else {
                    database.getPlaylistTracks(playlistId).map { it.toTrack(database.isLiked(it.videoId)) }
                }
                _uiState.update {
                    it.copy(
                        selectedPlaylist = it.selectedPlaylist?.copy(
                            tracks = updatedTracks,
                            trackCount = updatedTracks.size
                        )
                    )
                }
            }
            withContext(Dispatchers.Main) {
                val count = trackIds.size
                Toast.makeText(app, "Removed $count song${if (count > 1) "s" else ""} from playlist", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // --- UI NAVIGATION ---

    fun openFullScreenPlayer() {
        _uiState.update { it.copy(isFullScreenPlayerExpanded = true, isMiniBarDismissed = false) }
    }

    fun closeFullScreenPlayer() {
        closeAddToQueueSheet()
        _uiState.update { it.copy(isFullScreenPlayerExpanded = false) }
    }

    fun selectTab(tab: NavigationTab) {
        _uiState.update { it.copy(selectedTab = tab, selectedPlaylist = null, showSettingsScreen = false, showDownloadManager = false) }
        if (tab == NavigationTab.PROFILE) {
            refreshUsageMetrics()
        } else if (tab == NavigationTab.SEARCH) {
            loadSearchHistory()
            val activeSong = playerEngine.currentTrack.value
            if (_uiState.value.searchQuery.isBlank() && activeSong != null) {
                val curSuggested = _uiState.value.queueSuggestedTracks
                if (curSuggested.isNotEmpty() && _uiState.value.currentTrack.id == activeSong.videoId) {
                    _uiState.update {
                        it.copy(
                            searchSimilarAnchor = it.currentTrack,
                            searchSimilarTracks = curSuggested,
                            isLoadingSearchSimilar = false
                        )
                    }
                } else {
                    refreshCurrentTrackVibeSuggestions(activeSong)
                }
            }
        }
    }

    fun refreshUsageMetrics() {
        viewModelScope.launch(Dispatchers.IO) {
            val totalPlays = database.getTotalPlaysCount()
            val totalLiked = database.getLikedSongsCount()
            val totalPlaylists = database.getPlaylistsCount()
            val cachedStreams = database.getCachedStreamsCount()
            val cachedLyrics = database.getCachedLyricsCount()
            val downloadedCount = database.getDownloadedSongsCount()
            val downloadsMb = database.getTotalDownloadedSizeBytes(app) / (1024f * 1024f)
            val topSongs = database.getTopSongs(limit = 5)
            val topArtists = database.getTopArtists(limit = 5)
            val topPlaylists = database.getTopPlaylists(limit = 4)
            val topGenres = database.getTopGenres(limit = 5)
            val dailyPlays7Days = database.getDailyPlaysLast7Days()

            if (lifetimeListeningSeconds == 0L && totalPlays > 0) {
                val seeded = database.getEstimatedHistoryListeningSeconds()
                if (seeded > 0L) {
                    lifetimeListeningSeconds = seeded
                    statsPrefs.edit().putLong("lifetime_listening_seconds", lifetimeListeningSeconds).apply()
                }
            }

            var cacheBytes = 0L
            try {
                app.cacheDir.walkTopDown().forEach { file ->
                    if (file.isFile) cacheBytes += file.length()
                }
            } catch (e: Exception) {}

            val estimatedTotalBytes = cacheBytes + (cachedStreams + cachedLyrics) * 16384L
            val cacheMb = (estimatedTotalBytes / (1024f * 1024f)).coerceAtLeast(0.1f)

            val rt = Runtime.getRuntime()
            val usedMem = (rt.totalMemory() - rt.freeMemory()) / (1024 * 1024)
            val maxMem = rt.maxMemory() / (1024 * 1024)

            val audioSessionId = withContext(Dispatchers.Main) {
                try {
                    playerEngine.exoPlayer.audioSessionId
                } catch (e: Exception) {
                    0
                }
            }

            _usageMetrics.update {
                it.copy(
                    totalPlays = totalPlays,
                    totalLiked = totalLiked,
                    totalPlaylists = totalPlaylists,
                    cachedStreams = cachedStreams,
                    cachedLyrics = cachedLyrics,
                    downloadedTracksCount = downloadedCount,
                    downloadsSizeMb = downloadsMb,
                    estimatedCacheSizeMb = cacheMb,
                    listeningTimeSeconds = sessionListeningSeconds,
                    lifetimeListeningSeconds = lifetimeListeningSeconds,
                    topSongs = topSongs,
                    topArtists = topArtists,
                    topPlaylists = topPlaylists,
                    topGenres = topGenres,
                    dailyPlays7Days = dailyPlays7Days,
                    memoryUsedMb = usedMem,
                    memoryMaxMb = maxMem,
                    audioSessionId = audioSessionId
                )
            }
        }
    }

    fun clearCache() {
        viewModelScope.launch(Dispatchers.IO) {
            database.clearAllCache()
            try {
                app.clearMediaCache()
                app.cacheDir.listFiles()?.forEach { file ->
                    if (file.name != "media_cache") {
                        file.deleteRecursively()
                    }
                }
            } catch (e: Exception) {}
            refreshUsageMetrics()
        }
    }

    fun selectFilter(filter: String) {
        _uiState.update { it.copy(selectedFilter = filter) }
    }

    fun openPlaylist(playlist: Playlist) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                database.recordPlaylistPlay(playlist.id, playlist.title)
            }
            val isAlbum = playlist.isAlbum || playlist.id.startsWith("MPRE")
            val (currentTitle, currentDesc, currentCover, tracks) = withContext(Dispatchers.IO) {
                val localInfo = database.getPlaylistInfo(playlist.id)
                val title = localInfo?.title ?: playlist.title
                val desc = localInfo?.description ?: playlist.description
                val cover = localInfo?.coverUrl ?: playlist.thumbnailUrl

                val loadedTracks = if (playlist.isLikedSongs) {
                    database.getLikedSongs().map { it.toTrack(isLiked = true) }
                } else if (playlist.id.startsWith("shelf_")) {
                    val downloaded = database.getDownloadedPlaylistTracks(playlist.id)
                    if (downloaded.isNotEmpty()) {
                        downloaded.map { it.toTrack(database.isLiked(it.videoId)) }
                    } else {
                        playlist.tracks
                    }
                } else {
                    val localTracks = database.getPlaylistTracks(playlist.id)
                    if (localTracks.isNotEmpty()) {
                        localTracks.map { song ->
                            val thumb = song.thumbnailUrl?.ifBlank { null }
                                ?: cover?.ifBlank { null }
                                ?: playlist.thumbnailUrl?.ifBlank { null }
                                ?: "https://i.ytimg.com/vi/${song.videoId}/hqdefault.jpg"
                            song.copy(thumbnailUrl = thumb).toTrack(database.isLiked(song.videoId))
                        }
                    } else {
                        val downloaded = database.getDownloadedPlaylistTracks(playlist.id)
                        if (downloaded.isNotEmpty()) {
                            downloaded.map { it.toTrack(database.isLiked(it.videoId)) }
                        } else {
                            playlist.tracks.map { track ->
                                val thumb = track.thumbnailUrl?.ifBlank { null }
                                    ?: cover?.ifBlank { null }
                                    ?: playlist.thumbnailUrl?.ifBlank { null }
                                    ?: "https://i.ytimg.com/vi/${track.id}/hqdefault.jpg"
                                track.copy(thumbnailUrl = thumb)
                            }
                        }
                    }
                }
                listOf(title, desc, cover, loadedTracks)
            }

            @Suppress("UNCHECKED_CAST")
            val resolvedTitle = currentTitle as String
            val resolvedDesc = currentDesc as String
            val resolvedCover = currentCover as String?
            @Suppress("UNCHECKED_CAST")
            val resolvedTracks = tracks as List<Track>

            val canFetchOnline = resolvedTracks.isEmpty() &&
                !playlist.id.startsWith("UC") &&
                (playlist.id.startsWith("VL") ||
                    playlist.id.startsWith("MPRE") ||
                    playlist.id.startsWith("PL") ||
                    playlist.id.startsWith("RD") ||
                    playlist.id.startsWith("OLAK"))

            _uiState.update {
                it.copy(
                    selectedPlaylist = playlist.copy(
                        title = resolvedTitle,
                        description = resolvedDesc,
                        thumbnailUrl = resolvedCover,
                        tracks = resolvedTracks,
                        trackCount = resolvedTracks.size,
                        isAlbum = isAlbum
                    ),
                    isLoadingPlaylist = canFetchOnline,
                    showSettingsScreen = false
                )
            }

            if (canFetchOnline) {
                try {
                    val result = withContext(Dispatchers.IO) {
                        innerTube.getPlaylist(playlist.id)
                    }
                    val onlineTracks = withContext(Dispatchers.IO) {
                        result.tracks.map { song ->
                            val thumb = song.thumbnailUrl?.ifBlank { null }
                                ?: result.thumbnailUrl?.ifBlank { null }
                                ?: playlist.thumbnailUrl?.ifBlank { null }
                                ?: "https://i.ytimg.com/vi/${song.videoId}/hqdefault.jpg"
                            song.copy(thumbnailUrl = thumb).toTrack(database.isLiked(song.videoId))
                        }
                    }
                    if (_uiState.value.selectedPlaylist?.id == playlist.id) {
                        _uiState.update {
                            it.copy(
                                selectedPlaylist = it.selectedPlaylist?.let { cur ->
                                    val finalThumb = cur.thumbnailUrl ?: result.thumbnailUrl
                                    cur.copy(
                                        title = if (cur.title.isNotBlank()) cur.title else result.title,
                                        description = if (result.description.isNullOrBlank()) cur.description else result.description,
                                        creator = if (result.subtitle.isNullOrBlank()) cur.creator else result.subtitle,
                                        thumbnailUrl = finalThumb,
                                        tracks = onlineTracks,
                                        trackCount = onlineTracks.size,
                                        isAlbum = cur.isAlbum || result.isAlbum || cur.id.startsWith("MPRE")
                                    )
                                },
                                isLoadingPlaylist = false
                            )
                        }
                    }
                } finally {
                    if (_uiState.value.selectedPlaylist?.id == playlist.id && _uiState.value.isLoadingPlaylist) {
                        _uiState.update { it.copy(isLoadingPlaylist = false) }
                    }
                }
            }
        }
    }

    fun addAlbumAsPlaylist(album: Playlist) {
        viewModelScope.launch(Dispatchers.IO) {
            val existing = database.getAllPlaylists().find {
                it.title.equals(album.title, ignoreCase = true) &&
                    (it.coverUrl == album.thumbnailUrl || it.coverUrl.isNullOrEmpty() || album.thumbnailUrl.isNullOrEmpty())
            }
            if (existing != null) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(app, "\"${album.title}\" is already in your playlists", Toast.LENGTH_SHORT).show()
                }
                return@launch
            }

            val tracks = if (album.tracks.isNotEmpty()) {
                album.tracks
            } else {
                val result = innerTube.getPlaylist(album.id)
                result.tracks.map { song ->
                    val thumb = song.thumbnailUrl?.ifBlank { null }
                        ?: result.thumbnailUrl?.ifBlank { null }
                        ?: album.thumbnailUrl?.ifBlank { null }
                        ?: "https://i.ytimg.com/vi/${song.videoId}/hqdefault.jpg"
                    song.copy(thumbnailUrl = thumb).toTrack(database.isLiked(song.videoId))
                }
            }

            if (tracks.isEmpty()) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(app, "No tracks available to add", Toast.LENGTH_SHORT).show()
                }
                return@launch
            }

            val desc = album.description.ifEmpty { "Album by ${album.creator}" }
            val playlistId = database.createPlaylist(
                title = album.title,
                description = desc,
                coverUrl = album.thumbnailUrl
            )

            val songItems = tracks.map { track ->
                val thumb = track.thumbnailUrl?.ifBlank { null }
                    ?: album.thumbnailUrl?.ifBlank { null }
                    ?: "https://i.ytimg.com/vi/${track.id}/hqdefault.jpg"
                track.copy(thumbnailUrl = thumb, album = track.album.ifEmpty { album.title }).toSongItem()
            }
            database.addTracksToPlaylist(playlistId, songItems)

            refreshLibrary()

            withContext(Dispatchers.Main) {
                Toast.makeText(app, "Added \"${album.title}\" to playlists", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun openEditPlaylistDialog(playlist: Playlist) {
        _uiState.update { it.copy(showEditPlaylistDialog = true, playlistToEdit = playlist) }
    }

    fun closeEditPlaylistDialog() {
        _uiState.update { it.copy(showEditPlaylistDialog = false, playlistToEdit = null) }
    }

    fun renamePlaylist(playlistId: String, newTitle: String) {
        val trimmed = newTitle.trim()
        if (trimmed.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            database.renamePlaylist(playlistId, trimmed)
            refreshLibrary()
            if (_uiState.value.selectedPlaylist?.id == playlistId) {
                _uiState.update {
                    it.copy(selectedPlaylist = it.selectedPlaylist?.copy(title = trimmed))
                }
            }
            withContext(Dispatchers.Main) {
                Toast.makeText(app, "Playlist renamed to \"$trimmed\"", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun updatePlaylistCover(playlistId: String, imageUriString: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val savedCoverPath = saveCoverImageToInternalStorage(imageUriString, playlistId)
            database.updatePlaylistCover(playlistId, savedCoverPath)
            refreshLibrary()
            if (_uiState.value.selectedPlaylist?.id == playlistId) {
                _uiState.update {
                    it.copy(selectedPlaylist = it.selectedPlaylist?.copy(thumbnailUrl = savedCoverPath))
                }
            }
            withContext(Dispatchers.Main) {
                Toast.makeText(app, "Playlist cover updated", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun updatePlaylistDetails(playlistId: String, newTitle: String, newDescription: String?, newCoverUriString: String?) {
        val trimmedTitle = newTitle.trim().ifEmpty { "My Playlist" }
        viewModelScope.launch(Dispatchers.IO) {
            val savedCoverPath = if (!newCoverUriString.isNullOrEmpty() && (newCoverUriString.startsWith("content://") || newCoverUriString.startsWith("file://"))) {
                saveCoverImageToInternalStorage(newCoverUriString, playlistId)
            } else {
                newCoverUriString
            }

            database.updatePlaylist(playlistId, trimmedTitle, newDescription, savedCoverPath)
            refreshLibrary()
            if (_uiState.value.selectedPlaylist?.id == playlistId) {
                _uiState.update {
                    it.copy(
                        selectedPlaylist = it.selectedPlaylist?.let { pl ->
                            pl.copy(
                                title = trimmedTitle,
                                description = newDescription ?: pl.description,
                                thumbnailUrl = savedCoverPath ?: pl.thumbnailUrl
                            )
                        }
                    )
                }
            }
            withContext(Dispatchers.Main) {
                Toast.makeText(app, "Playlist details updated", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun saveCoverImageToInternalStorage(uriString: String, playlistId: String): String {
        return try {
            val uri = android.net.Uri.parse(uriString)
            val coversDir = java.io.File(app.filesDir, "covers").apply { mkdirs() }
            // Clean up any existing cover files for this playlist to prevent storage bloat and stale cache
            coversDir.listFiles()?.filter { it.name.startsWith("playlist_${playlistId}") }?.forEach {
                try { it.delete() } catch (e: Exception) {}
            }
            val destFile = java.io.File(coversDir, "playlist_${playlistId}_${System.currentTimeMillis()}.jpg")
            app.contentResolver.openInputStream(uri)?.use { input ->
                java.io.FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            }
            destFile.absolutePath
        } catch (e: Exception) {
            android.util.Log.w("PlaybackViewModel", "Failed to save cover image", e)
            uriString
        }
    }

    fun openAddSongsSheet() {
        _uiState.update {
            it.copy(
                showAddSongsSheet = true,
                playlistSearchQuery = "",
                playlistSearchResults = emptyList(),
                isSearchingForPlaylist = false
            )
        }
    }

    fun closeAddSongsSheet() {
        playlistSearchJob?.cancel()
        _uiState.update {
            it.copy(
                showAddSongsSheet = false,
                playlistSearchQuery = "",
                playlistSearchResults = emptyList(),
                isSearchingForPlaylist = false
            )
        }
    }

    fun onPlaylistSearchQueryChanged(query: String) {
        _uiState.update { it.copy(playlistSearchQuery = query) }
        playlistSearchJob?.cancel()

        if (query.trim().isEmpty()) {
            _uiState.update { it.copy(playlistSearchResults = emptyList(), isSearchingForPlaylist = false) }
            return
        }

        playlistSearchJob = viewModelScope.launch {
            delay(350)
            _uiState.update { it.copy(isSearchingForPlaylist = true) }
            val songs = innerTube.searchSongs(query)
            val tracks = songs.map { it.toTrack(database.isLiked(it.videoId)) }
            _uiState.update { it.copy(playlistSearchResults = tracks, isSearchingForPlaylist = false) }
        }
    }

    fun closePlaylist() {
        closeAddSongsSheet()
        _uiState.update { it.copy(selectedPlaylist = null, isLoadingPlaylist = false) }
    }

    // --- PLAYLIST QR SHARING & IMPORTING ---

    fun openSharePlaylistQr(playlist: Playlist) {
        viewModelScope.launch {
            val resolvedTracks = if (playlist.tracks.isNotEmpty()) {
                playlist.tracks
            } else {
                withContext(Dispatchers.IO) {
                    when {
                        playlist.isLikedSongs -> database.getLikedSongs().map { it.toTrack(isLiked = true) }
                        else -> {
                            val likedIds = database.getLikedVideoIds()
                            val local = database.getPlaylistTracks(playlist.id)
                            if (local.isNotEmpty()) {
                                local.map { it.toTrack(it.videoId in likedIds) }
                            } else {
                                database.getDownloadedPlaylistTracks(playlist.id)
                                    .map { it.toTrack(it.videoId in likedIds) }
                            }
                        }
                    }
                }
            }

            if (resolvedTracks.isEmpty()) {
                Toast.makeText(app, "Add songs to this playlist before sharing", Toast.LENGTH_SHORT).show()
                return@launch
            }

            _uiState.update {
                it.copy(
                    playlistToShareQr = playlist.copy(
                        tracks = resolvedTracks,
                        trackCount = resolvedTracks.size
                    )
                )
            }
        }
    }

    fun closeSharePlaylistQr() {
        _uiState.update { it.copy(playlistToShareQr = null) }
    }

    fun openQrScanner() {
        _uiState.update { it.copy(showQrScanner = true) }
    }

    fun closeQrScanner() {
        _uiState.update { it.copy(showQrScanner = false) }
    }

    fun importPlaylistFromQrString(rawQr: String) {
        if (rawQr.isBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isImportingPlaylistQr = true) }
            val decoded = withContext(Dispatchers.IO) {
                PlaylistShareCodec.decode(rawQr)
            }
            decoded.onSuccess { shared ->
                importSharedPlaylist(shared)
            }.onFailure { err ->
                _uiState.update { it.copy(isImportingPlaylistQr = false) }
                Toast.makeText(
                    app,
                    err.message ?: "Invalid Koi playlist QR code",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    fun importPlaylistFromImageUri(imageUri: Uri) {
        if (_uiState.value.isImportingPlaylistQr) return
        viewModelScope.launch {
            _uiState.update { it.copy(isImportingPlaylistQr = true) }
            val qrResult = QrCodeHelper.decodeQrFromImageUri(app, imageUri)
            val qrText = qrResult.getOrNull()
            if (qrText == null) {
                _uiState.update { it.copy(isImportingPlaylistQr = false) }
                Toast.makeText(
                    app,
                    qrResult.exceptionOrNull()?.message ?: "No QR code found in this image",
                    Toast.LENGTH_SHORT
                ).show()
                return@launch
            }

            val decoded = withContext(Dispatchers.IO) {
                PlaylistShareCodec.decode(qrText)
            }
            decoded.onSuccess { shared ->
                importSharedPlaylist(shared)
            }.onFailure {
                _uiState.update { it.copy(isImportingPlaylistQr = false) }
                Toast.makeText(
                    app,
                    "This QR code is not a valid Koi playlist",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    private suspend fun importSharedPlaylist(shared: PlaylistShareCodec.SharedPlaylistData) {
        val (targetPlaylist, alreadyExisted) = withContext(Dispatchers.IO) {
            val newTrackIds = shared.songs.map { it.videoId }
            val existingMatch = database.getAllPlaylists().firstOrNull { info ->
                info.title.equals(shared.title, ignoreCase = true) &&
                    database.getPlaylistTracks(info.id).map { it.videoId } == newTrackIds
            }

            if (existingMatch != null) {
                val existingTracks = database.getPlaylistTracks(existingMatch.id)
                    .map { it.toTrack(database.isLiked(it.videoId)) }
                val pl = Playlist(
                    id = existingMatch.id,
                    title = existingMatch.title,
                    description = existingMatch.description ?: "${existingTracks.size} songs",
                    trackCount = existingTracks.size,
                    thumbnailUrl = existingMatch.coverUrl,
                    creator = "You",
                    tracks = existingTracks
                )
                pl to true
            } else {
                val createdId = database.createPlaylist(
                    title = shared.title,
                    description = shared.description.ifBlank { null },
                    coverUrl = shared.coverUrl
                )
                database.addTracksToPlaylist(createdId, shared.songs)
                val savedTracks = database.getPlaylistTracks(createdId)
                    .map { it.toTrack(database.isLiked(it.videoId)) }
                val pl = Playlist(
                    id = createdId,
                    title = shared.title,
                    description = shared.description.ifBlank { "${savedTracks.size} songs" },
                    trackCount = savedTracks.size,
                    thumbnailUrl = shared.coverUrl ?: savedTracks.firstOrNull()?.thumbnailUrl,
                    creator = "You",
                    tracks = savedTracks
                )
                pl to false
            }
        }

        refreshLibrary()
        refreshUsageMetrics()

        _uiState.update {
            it.copy(
                selectedTab = NavigationTab.YOUR_LIBRARY,
                showQrScanner = false,
                isImportingPlaylistQr = false,
                showSettingsScreen = false,
                showDownloadManager = false,
                isFullScreenPlayerExpanded = false,
                artistStack = emptyList(),
                currentArtistProfile = null,
                showOnboardingTutorial = false,
                playlistToShareQr = null
            )
        }
        openPlaylist(targetPlaylist)

        val message = if (alreadyExisted) {
            "\"${targetPlaylist.title}\" is already in your library"
        } else {
            "Added playlist \"${targetPlaylist.title}\" (${shared.songs.size} songs)"
        }
        Toast.makeText(app, message, Toast.LENGTH_LONG).show()
    }

    // --- 8D AUDIO & DSP METHODS ---

    private fun loadCustomPresets() {
        viewModelScope.launch(Dispatchers.IO) {
            val raw = database.getCustomPresets()
            val parsed = linkedMapOf<String, AudioDspConfig>()
            raw.forEach { (name, json) ->
                AudioDspConfig.fromJson(json)?.let { cfg ->
                    parsed[name] = cfg.copy(eqPreset = name, eqEnabled = true)
                }
            }
            _customPresets.value = parsed
        }
    }

    fun saveCustomPreset(name: String): Boolean {
        val cleanName = name.trim()
        if (cleanName.isBlank()) return false
        if (EqPresets.SPEC_MAP.keys.any { it.equals(cleanName, ignoreCase = true) } ||
            cleanName.equals("Custom", ignoreCase = true)
        ) {
            Toast.makeText(app, "Choose a unique name for your custom profile", Toast.LENGTH_SHORT).show()
            return false
        }
        val snapshot = _dspConfig.value.copy(
            eqEnabled = true,
            eqPreset = cleanName
        )
        viewModelScope.launch(Dispatchers.IO) {
            database.saveCustomPreset(cleanName, snapshot.toJson())
        }
        _customPresets.update { it + (cleanName to snapshot) }
        updateDspConfig(snapshot)
        Toast.makeText(app, "Saved EQ preset \"$cleanName\"", Toast.LENGTH_SHORT).show()
        return true
    }

    fun deleteCustomPreset(name: String) {
        viewModelScope.launch(Dispatchers.IO) {
            database.deleteCustomPreset(name)
        }
        _customPresets.update { it - name }
        val current = _dspConfig.value
        if (current.eqPreset == name) {
            updateDspConfig(current.copy(eqPreset = "Custom"))
        }
        Toast.makeText(app, "Deleted \"$name\"", Toast.LENGTH_SHORT).show()
    }

    fun getProfileConfig(profile: AudioProfile, mode: SpatialMode = _dspConfig.value.spatialMode): AudioDspConfig {
        val key = "dsp_config_${mode.name}_${profile.name}"
        val savedJson = prefs.getString(key, null)
        if (savedJson != null) {
            val parsed = AudioDspConfig.fromJson(savedJson)
            if (parsed != null) return parsed
        }
        return AudioDspConfig.createConfig(mode, profile)
    }

    fun updateDspConfig(newConfig: AudioDspConfig) {
        _dspConfig.value = newConfig
        if (_uiState.value.selectedEqPreset != newConfig.eqPreset) {
            _uiState.update { it.copy(selectedEqPreset = newConfig.eqPreset) }
        }
        playerEngine.applyDspConfig(newConfig)
        prefs.edit().putString("last_dsp_config", newConfig.toJson()).apply()
        val key = "dsp_config_${newConfig.spatialMode.name}_${newConfig.activeProfile.name}"
        prefs.edit().putString(key, newConfig.toJson()).apply()
        if (newConfig.perTrackMemoryEnabled) {
            val trackId = _uiState.value.currentTrack.id
            if (trackId.isNotEmpty()) {
                viewModelScope.launch(Dispatchers.IO) {
                    database.saveTrackSettings(trackId, newConfig.toJson())
                }
            }
        }
    }

    private fun mergeEqAndGlobalState(baseConfig: AudioDspConfig, current: AudioDspConfig): AudioDspConfig {
        val isSlowed = current.eqPreset == "Slowed + Reverbed"
        return baseConfig.copy(
            masterEnabled = current.masterEnabled,
            abBypass = current.abBypass,
            safeMode = current.safeMode,
            eqEnabled = current.eqEnabled,
            eqPreset = current.eqPreset,
            eqBands = current.eqBands,
            eqPreampDb = current.eqPreampDb,
            autoHeadroomEnabled = current.autoHeadroomEnabled,
            playbackSpeed = current.playbackSpeed,
            pitchSemitones = current.pitchSemitones,
            lockPitchWithSpeed = current.lockPitchWithSpeed,
            perTrackMemoryEnabled = current.perTrackMemoryEnabled,
            reverbLevel = if (isSlowed) maxOf(baseConfig.reverbLevel, 0.42f) else baseConfig.reverbLevel,
            roomSize = if (isSlowed) maxOf(baseConfig.roomSize, 0.74f) else baseConfig.roomSize
        )
    }

    fun cycleSpatialMode() {
        val nextMode = when (_dspConfig.value.spatialMode) {
            SpatialMode.OFF -> SpatialMode.MODE_8D
            SpatialMode.MODE_8D -> SpatialMode.MODE_16D
            SpatialMode.MODE_16D -> SpatialMode.OFF
        }
        setSpatialMode(nextMode)
    }

    fun setSpatialMode(mode: SpatialMode) {
        val current = _dspConfig.value
        val baseConfig = getProfileConfig(current.activeProfile, mode)
        updateDspConfig(mergeEqAndGlobalState(baseConfig, current))
    }

    fun selectProfile(profile: AudioProfile) {
        val current = _dspConfig.value
        val baseConfig = getProfileConfig(profile, current.spatialMode)
        updateDspConfig(mergeEqAndGlobalState(baseConfig, current))
    }

    fun resetProfile(profile: AudioProfile, mode: SpatialMode = _dspConfig.value.spatialMode) {
        val defaultConfig = AudioDspConfig.createConfig(mode, profile)
        prefs.edit()
            .remove("dsp_config_${mode.name}_${profile.name}")
            .apply()
        val current = _dspConfig.value
        if (profile == current.activeProfile && mode == current.spatialMode) {
            updateDspConfig(mergeEqAndGlobalState(defaultConfig, current))
        } else {
            updateDspConfig(defaultConfig)
        }
    }

    fun resetCurrentProfile() {
        resetProfile(_dspConfig.value.activeProfile, _dspConfig.value.spatialMode)
    }

    fun resetEqualizerAndTone() {
        val current = _dspConfig.value
        val profileDefaults = AudioDspConfig.createConfig(current.spatialMode, current.activeProfile)
        updateDspConfig(
            profileDefaults.copy(
                masterEnabled = current.masterEnabled,
                abBypass = false,
                safeMode = current.safeMode,
                perTrackMemoryEnabled = current.perTrackMemoryEnabled,
                eqEnabled = false,
                eqPreset = "Flat",
                eqBands = listOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f),
                eqPreampDb = 0.0f,
                autoHeadroomEnabled = true
            )
        )
    }

    fun openProfileSelectorSheet() {
        _uiState.update { it.copy(showProfileSelectorSheet = true) }
    }

    fun closeProfileSelectorSheet() {
        _uiState.update { it.copy(showProfileSelectorSheet = false) }
    }

    fun toggle8d() {
        cycleSpatialMode()
    }

    fun toggleMasterEffects() {
        updateDspConfig(_dspConfig.value.copy(masterEnabled = !_dspConfig.value.masterEnabled))
    }

    fun toggleAbBypass() {
        updateDspConfig(_dspConfig.value.copy(abBypass = !_dspConfig.value.abBypass))
    }

    fun toggleSafeMode() {
        updateDspConfig(_dspConfig.value.copy(safeMode = !_dspConfig.value.safeMode))
    }

    fun resetToFlat() {
        updateDspConfig(AudioDspConfig.createConfig(SpatialMode.OFF, AudioProfile.BALANCED))
    }

    fun openEightDStudioSheet() {
        _uiState.update { it.copy(showEightDStudioSheet = true) }
    }

    fun closeEightDStudioSheet() {
        _uiState.update { it.copy(showEightDStudioSheet = false) }
    }

    fun openEqualizerSheet(fromSettings: Boolean = false) {
        _uiState.update { it.copy(showEqualizerSheet = true, isEqualizerFromSettings = fromSettings) }
    }

    fun closeEqualizerSheet() {
        _uiState.update { it.copy(showEqualizerSheet = false) }
    }

    fun selectEqPreset(presetName: String) {
        _uiState.update { it.copy(selectedEqPreset = presetName) }
        val current = _dspConfig.value
        val profileDefaults = AudioDspConfig.createConfig(current.spatialMode, current.activeProfile)
        val wasFxPreset = current.eqPreset == "Nightcore" || current.eqPreset == "Slowed + Reverbed"

        // Check user custom presets first
        val customPreset = _customPresets.value[presetName]
        if (customPreset != null) {
            updateDspConfig(
                current.copy(
                    eqEnabled = true,
                    eqPreset = presetName,
                    eqBands = customPreset.eqBands,
                    eqPreampDb = customPreset.eqPreampDb,
                    autoHeadroomEnabled = customPreset.autoHeadroomEnabled,
                    bassBoostEnabled = customPreset.bassBoostEnabled,
                    bassBoostFreq = customPreset.bassBoostFreq,
                    bassBoostGainDb = customPreset.bassBoostGainDb,
                    trebleClarityDb = customPreset.trebleClarityDb,
                    vocalPresenceDb = customPreset.vocalPresenceDb,
                    microDetailLevel = customPreset.microDetailLevel,
                    stereoWidth = customPreset.stereoWidth,
                    crossfeed = customPreset.crossfeed,
                    crossfeedAmount = customPreset.crossfeedAmount,
                    playbackSpeed = if (wasFxPreset) 1.0f else current.playbackSpeed,
                    pitchSemitones = if (wasFxPreset) 0.0f else current.pitchSemitones,
                    reverbLevel = if (wasFxPreset) profileDefaults.reverbLevel else current.reverbLevel,
                    roomSize = if (wasFxPreset) profileDefaults.roomSize else current.roomSize
                )
            )
            return
        }

        val presetBands = EqPresets.PRESETS[presetName] ?: floatArrayOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f)
        val bandList = presetBands.toList()

        when (presetName) {
            "Flat" -> {
                updateDspConfig(
                    current.copy(
                        eqEnabled = false,
                        eqPreset = "Flat",
                        eqBands = bandList,
                        eqPreampDb = 0.0f,
                        playbackSpeed = 1.0f,
                        pitchSemitones = 0.0f,
                        reverbLevel = if (wasFxPreset) profileDefaults.reverbLevel else current.reverbLevel,
                        roomSize = if (wasFxPreset) profileDefaults.roomSize else current.roomSize,
                        bassBoostGainDb = if (wasFxPreset) profileDefaults.bassBoostGainDb else current.bassBoostGainDb,
                        bassBoostFreq = if (wasFxPreset) profileDefaults.bassBoostFreq else current.bassBoostFreq,
                        bassBoostEnabled = if (wasFxPreset) profileDefaults.bassBoostEnabled else current.bassBoostEnabled,
                        trebleClarityDb = if (wasFxPreset) profileDefaults.trebleClarityDb else current.trebleClarityDb
                    )
                )
            }
            "Nightcore" -> {
                updateDspConfig(
                    current.copy(
                        eqEnabled = true,
                        eqPreset = "Nightcore",
                        eqBands = bandList,
                        playbackSpeed = 1.25f,
                        pitchSemitones = 3.5f,
                        trebleClarityDb = maxOf(current.trebleClarityDb, 1.5f),
                        roomSize = 0.40f,
                        reverbLevel = maxOf(current.reverbLevel, 0.10f)
                    )
                )
            }
            "Slowed + Reverbed" -> {
                updateDspConfig(
                    current.copy(
                        eqEnabled = true,
                        eqPreset = "Slowed + Reverbed",
                        eqBands = bandList,
                        playbackSpeed = 0.85f,
                        pitchSemitones = -2.5f,
                        roomSize = 0.74f,
                        reverbLevel = 0.42f,
                        bassBoostEnabled = true,
                        bassBoostFreq = BassBoostFrequency.FREQ_60HZ,
                        bassBoostGainDb = maxOf(current.bassBoostGainDb, 2.5f)
                    )
                )
            }
            else -> {
                updateDspConfig(
                    current.copy(
                        eqEnabled = true,
                        eqPreset = presetName,
                        eqBands = bandList,
                        playbackSpeed = if (wasFxPreset) 1.0f else current.playbackSpeed,
                        pitchSemitones = if (wasFxPreset) 0.0f else current.pitchSemitones,
                        reverbLevel = if (wasFxPreset) profileDefaults.reverbLevel else current.reverbLevel,
                        roomSize = if (wasFxPreset) profileDefaults.roomSize else current.roomSize,
                        bassBoostGainDb = if (wasFxPreset) profileDefaults.bassBoostGainDb else current.bassBoostGainDb,
                        bassBoostFreq = if (wasFxPreset) profileDefaults.bassBoostFreq else current.bassBoostFreq,
                        bassBoostEnabled = if (wasFxPreset) profileDefaults.bassBoostEnabled else current.bassBoostEnabled,
                        trebleClarityDb = if (wasFxPreset) profileDefaults.trebleClarityDb else current.trebleClarityDb
                    )
                )
            }
        }
    }

    fun setEqBand(bandIndex: Int, gainDb: Float) {
        val current = _dspConfig.value
        val bands = current.eqBands.toMutableList()
        if (bandIndex in 0 until bands.size) {
            val snapped = (kotlin.math.round(gainDb.coerceIn(-12f, 12f) * 2f) / 2f)
            bands[bandIndex] = snapped
            _uiState.update { it.copy(selectedEqPreset = "Custom") }
            updateDspConfig(
                current.copy(
                    eqEnabled = true,
                    eqPreset = "Custom",
                    eqBands = bands
                )
            )
        }
    }

    fun toggleEq(enabled: Boolean) {
        val current = _dspConfig.value
        updateDspConfig(current.copy(eqEnabled = enabled))
    }

    // --- SLEEP TIMER WITH VOLUME FADEOUT ---

    fun setSleepTimer(minutes: Int) {
        setSleepTimerSeconds(minutes * 60)
    }

    fun setSleepTimerSeconds(totalSeconds: Int) {
        sleepTimerJob?.cancel()
        if (totalSeconds <= 0) {
            _uiState.update {
                it.copy(
                    sleepTimerRemainingSeconds = 0,
                    sleepTimerTotalSeconds = 0
                )
            }
            playerEngine.setVolume(1.0f)
            return
        }
        val clampedTotal = totalSeconds.coerceAtMost(24 * 3600 - 1)
        val fadeWindowSecs = minOf(60, clampedTotal).coerceAtLeast(1)
        _uiState.update {
            it.copy(
                sleepTimerRemainingSeconds = clampedTotal,
                sleepTimerTotalSeconds = clampedTotal,
                lastSleepTimerSeconds = clampedTotal
            )
        }
        sleepTimerJob = viewModelScope.launch {
            var totalSecs = clampedTotal
            while (totalSecs > 0) {
                _uiState.update { it.copy(sleepTimerRemainingSeconds = totalSecs) }
                // Smooth volume fade during the final window (up to 60 seconds)
                if (totalSecs <= fadeWindowSecs) {
                    val fadeFraction = totalSecs / fadeWindowSecs.toFloat()
                    playerEngine.setVolume(fadeFraction)
                } else {
                    playerEngine.setVolume(1.0f)
                }
                delay(1000)
                totalSecs--
            }
            _uiState.update {
                it.copy(
                    sleepTimerRemainingSeconds = 0,
                    sleepTimerTotalSeconds = 0
                )
            }
            withContext(Dispatchers.Main) {
                playerEngine.setVolume(0.0f)
                if (_uiState.value.isPlaying) {
                    playerEngine.togglePlayPause()
                }
                delay(500)
                playerEngine.setVolume(1.0f)
            }
        }
    }

    fun cancelSleepTimer() {
        setSleepTimerSeconds(0)
    }

    // --- DOWNLOAD MANAGEMENT & OFFLINE STREAMING ---

    private var playlistDownloadJob: Job? = null

    fun openDownloadManager() {
        refreshDownloads()
        _uiState.update { it.copy(showDownloadManager = true, showSettingsScreen = false) }
    }

    fun closeDownloadManager() {
        _uiState.update { it.copy(showDownloadManager = false) }
    }

    fun refreshDownloads() {
        viewModelScope.launch(Dispatchers.IO) {
            val songs = database.getDownloadedSongs().map {
                it.toTrack(isLiked = database.isLiked(it.videoId), isDownloaded = true)
            }
            val playlists = database.getDownloadedPlaylists()
            val videoIds = database.getAllDownloadedVideoIds()
            val playlistIds = database.getAllDownloadedPlaylistIds()
            val currentDownloaded = database.isDownloaded(_uiState.value.currentTrack.id)
            val sizeBytes = database.getTotalDownloadedSizeBytes(app)

            _uiState.update {
                it.copy(
                    downloadedSongs = songs,
                    downloadedPlaylists = playlists,
                    downloadedSongIds = videoIds,
                    downloadedPlaylistIds = playlistIds,
                    isDownloaded = currentDownloaded,
                    totalDownloadSizeBytes = sizeBytes,
                    queueTracks = it.queueTracks.map { t -> t.copy(isDownloaded = t.id in videoIds) }
                )
            }
        }
    }

    private val downloadPrefs = app.getSharedPreferences("koi_download_prefs", Context.MODE_PRIVATE)

    fun getSavedDownloadFormat(): AudioFormat {
        val name = downloadPrefs.getString("preferred_format", AudioFormat.M4A.name)
        return try { AudioFormat.valueOf(name!!) } catch (e: Exception) { AudioFormat.M4A }
    }

    fun getSavedDownloadQuality(): AudioQuality {
        val name = downloadPrefs.getString("preferred_quality", AudioQuality.HIGH.name)
        return try { AudioQuality.valueOf(name!!) } catch (e: Exception) { AudioQuality.HIGH }
    }

    fun saveDownloadPreferences(format: AudioFormat, quality: AudioQuality) {
        downloadPrefs.edit()
            .putString("preferred_format", format.name)
            .putString("preferred_quality", quality.name)
            .apply()
        _uiState.update {
            it.copy(
                preferredDownloadFormat = format,
                preferredDownloadQuality = quality
            )
        }
    }

    fun openStreamingQualitySheet() {
        _uiState.update { it.copy(showStreamingQualitySheet = true) }
    }

    fun closeStreamingQualitySheet() {
        _uiState.update { it.copy(showStreamingQualitySheet = false) }
    }

    fun setStreamingQuality(quality: StreamQuality) {
        playerEngine.setStreamingQuality(quality)
        _uiState.update { it.copy(preferredStreamingQuality = quality) }
    }

    fun requestDownloadTrack(track: Track) {
        if (_uiState.value.downloadedSongIds.contains(track.id) && database.isDownloaded(track.id)) {
            deleteDownloadedSong(track)
            viewModelScope.launch(Dispatchers.Main) {
                Toast.makeText(app, "Removed \"${track.title}\" from downloads", Toast.LENGTH_SHORT).show()
            }
            return
        }

        if (_uiState.value.activeDownload.isDownloading && _uiState.value.activeDownload.currentItemTitle == track.title) {
            cancelPlaylistDownload()
            viewModelScope.launch(Dispatchers.Main) {
                Toast.makeText(app, "Download cancelled", Toast.LENGTH_SHORT).show()
            }
            return
        }

        _uiState.update {
            it.copy(
                showDownloadOptionsSheet = true,
                downloadOptionsTargetTrack = track,
                downloadOptionsTargetPlaylist = null,
                preferredDownloadFormat = getSavedDownloadFormat(),
                preferredDownloadQuality = getSavedDownloadQuality()
            )
        }
    }

    fun requestDownloadPlaylist(playlist: Playlist) {
        if (_uiState.value.downloadedPlaylistIds.contains(playlist.id)) {
            removeDownloadedPlaylist(playlist.id)
            viewModelScope.launch(Dispatchers.Main) {
                Toast.makeText(app, "Removed playlist from downloads", Toast.LENGTH_SHORT).show()
            }
            return
        }

        if (_uiState.value.activeDownload.isDownloading && _uiState.value.activeDownload.playlistId == playlist.id) {
            cancelPlaylistDownload()
            viewModelScope.launch(Dispatchers.Main) {
                Toast.makeText(app, "Download cancelled", Toast.LENGTH_SHORT).show()
            }
            return
        }

        _uiState.update {
            it.copy(
                showDownloadOptionsSheet = true,
                downloadOptionsTargetTrack = null,
                downloadOptionsTargetPlaylist = playlist,
                preferredDownloadFormat = getSavedDownloadFormat(),
                preferredDownloadQuality = getSavedDownloadQuality()
            )
        }
    }

    fun closeDownloadOptionsSheet() {
        _uiState.update {
            it.copy(
                showDownloadOptionsSheet = false,
                downloadOptionsTargetTrack = null,
                downloadOptionsTargetPlaylist = null
            )
        }
    }

    fun confirmDownload(format: AudioFormat, quality: AudioQuality) {
        val targetTrack = _uiState.value.downloadOptionsTargetTrack
        val targetPlaylist = _uiState.value.downloadOptionsTargetPlaylist
        closeDownloadOptionsSheet()
        saveDownloadPreferences(format, quality)

        if (targetTrack != null) {
            downloadTrack(targetTrack, format, quality)
        } else if (targetPlaylist != null) {
            downloadPlaylist(targetPlaylist, format, quality)
        }
    }

    fun downloadTrack(
        track: Track,
        format: AudioFormat = getSavedDownloadFormat(),
        quality: AudioQuality = getSavedDownloadQuality()
    ) {
        if (_uiState.value.downloadedSongIds.contains(track.id) && database.isDownloaded(track.id)) {
            deleteDownloadedSong(track)
            viewModelScope.launch(Dispatchers.Main) {
                Toast.makeText(app, "Removed \"${track.title}\" from downloads", Toast.LENGTH_SHORT).show()
            }
            return
        }

        if (_uiState.value.activeDownload.isDownloading && _uiState.value.activeDownload.currentItemTitle == track.title) {
            cancelPlaylistDownload()
            viewModelScope.launch(Dispatchers.Main) {
                Toast.makeText(app, "Download cancelled", Toast.LENGTH_SHORT).show()
            }
            return
        }

        viewModelScope.launch(Dispatchers.Main) {
            Toast.makeText(app, "Downloading \"${track.title}\" (${format.displayName} • ${quality.displayName})...", Toast.LENGTH_SHORT).show()
        }

        playlistDownloadJob?.cancel()
        playlistDownloadJob = viewModelScope.launch(Dispatchers.IO) {
            _uiState.update {
                it.copy(
                    activeDownload = ActiveDownloadState(
                        isDownloading = true,
                        currentItemTitle = track.title,
                        totalCount = 1,
                        completedCount = 0,
                        progressFraction = 0f
                    )
                )
            }

            val file = downloaderEngine.downloadTrack(track, format, quality) { progress ->
                _uiState.update {
                    it.copy(
                        activeDownload = it.activeDownload.copy(
                            progressFraction = progress.progressFraction,
                            currentItemTitle = track.title
                        )
                    )
                }
            }

            _uiState.update {
                it.copy(activeDownload = ActiveDownloadState(isDownloading = false))
            }
            refreshDownloads()

            withContext(Dispatchers.Main) {
                if (file != null && file.exists()) {
                    Toast.makeText(app, "Downloaded \"${track.title}\" (${format.displayName})", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(app, "Failed to download \"${track.title}\"", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    fun toggleDownload(track: Track) {
        requestDownloadTrack(track)
    }

    fun downloadPlaylist(
        playlist: Playlist,
        format: AudioFormat = getSavedDownloadFormat(),
        quality: AudioQuality = getSavedDownloadQuality()
    ) {
        if (_uiState.value.activeDownload.isDownloading && _uiState.value.activeDownload.playlistId == playlist.id) {
            cancelPlaylistDownload()
            viewModelScope.launch(Dispatchers.Main) {
                Toast.makeText(app, "Download cancelled", Toast.LENGTH_SHORT).show()
            }
            return
        }

        if (_uiState.value.downloadedPlaylistIds.contains(playlist.id)) {
            removeDownloadedPlaylist(playlist.id)
            viewModelScope.launch(Dispatchers.Main) {
                Toast.makeText(app, "Removed playlist from downloads", Toast.LENGTH_SHORT).show()
            }
            return
        }

        viewModelScope.launch {
            val tracksToDownload = if (playlist.tracks.isNotEmpty()) {
                playlist.tracks
            } else if (playlist.isLikedSongs) {
                withContext(Dispatchers.IO) { database.getLikedSongs().map { it.toTrack(true) } }
            } else {
                val localTracks = withContext(Dispatchers.IO) { database.getPlaylistTracks(playlist.id) }
                if (localTracks.isNotEmpty()) localTracks.map { it.toTrack(database.isLiked(it.videoId)) }
                else withContext(Dispatchers.IO) { database.getDownloadedPlaylistTracks(playlist.id).map { it.toTrack(database.isLiked(it.videoId)) } }
            }

            if (tracksToDownload.isEmpty()) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(app, "Playlist is empty", Toast.LENGTH_SHORT).show()
                }
                return@launch
            }

            withContext(Dispatchers.Main) {
                Toast.makeText(app, "Downloading playlist \"${playlist.title}\" (${tracksToDownload.size} songs • ${format.displayName})...", Toast.LENGTH_SHORT).show()
            }

            playlistDownloadJob?.cancel()
            playlistDownloadJob = viewModelScope.launch(Dispatchers.IO) {
                val total = tracksToDownload.size
                _uiState.update {
                    it.copy(
                        activeDownload = ActiveDownloadState(
                            isDownloading = true,
                            playlistId = playlist.id,
                            playlistTitle = playlist.title,
                            totalCount = total,
                            completedCount = 0,
                            progressFraction = 0f
                        )
                    )
                }

                val songItems = mutableListOf<SongItem>()

                for ((index, track) in tracksToDownload.withIndex()) {
                    if (!isActive) break

                    val songItem = track.toSongItem()
                    songItems.add(songItem)

                    val existingPath = database.getDownloadedFilePath(track.id)
                    if (existingPath != null && File(existingPath).exists() && File(existingPath).length() > 0) {
                        _uiState.update {
                            it.copy(
                                activeDownload = it.activeDownload.copy(
                                    currentItemTitle = track.title,
                                    completedCount = index + 1,
                                    progressFraction = (index + 1).toFloat() / total
                                )
                            )
                        }
                        continue
                    }

                    _uiState.update {
                        it.copy(
                            activeDownload = it.activeDownload.copy(
                                currentItemTitle = track.title,
                                completedCount = index,
                                progressFraction = index.toFloat() / total
                            )
                        )
                    }

                    downloaderEngine.downloadTrack(track, format, quality) { progress ->
                        val trackContribution = progress.progressFraction / total
                        val currentBase = index.toFloat() / total
                        _uiState.update {
                            it.copy(
                                activeDownload = it.activeDownload.copy(
                                    progressFraction = (currentBase + trackContribution).coerceIn(0f, 1f),
                                    currentItemTitle = track.title
                                )
                            )
                        }
                    }

                    _uiState.update {
                        it.copy(
                            activeDownload = it.activeDownload.copy(
                                completedCount = index + 1,
                                progressFraction = (index + 1).toFloat() / total
                            )
                        )
                    }
                }

                if (isActive) {
                    database.saveDownloadedPlaylist(playlist, songItems)
                    _uiState.update {
                        it.copy(activeDownload = ActiveDownloadState(isDownloading = false))
                    }
                    refreshDownloads()
                    withContext(Dispatchers.Main) {
                        Toast.makeText(app, "Downloaded playlist \"${playlist.title}\"", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    fun cancelPlaylistDownload() {
        playlistDownloadJob?.cancel()
        playlistDownloadJob = null
        _uiState.update {
            it.copy(activeDownload = ActiveDownloadState(isDownloading = false))
        }
        refreshDownloads()
    }

    fun deleteDownloadedSong(track: Track) {
        viewModelScope.launch(Dispatchers.IO) {
            val path = database.getDownloadedFilePath(track.id)
            database.removeDownload(track.id)
            try {
                if (path != null) {
                    val f = File(path)
                    if (f.exists()) f.delete()
                }
                File(app.filesDir, "downloads/${track.id}.m4a").delete()
                File(app.filesDir, "downloads/${track.id}.mp3").delete()
                File(app.filesDir, "downloads/temp/${track.id}.raw").delete()
            } catch (_: Exception) {}
            refreshDownloads()
            if (_uiState.value.currentTrack.id == track.id) {
                _uiState.update { it.copy(isDownloaded = false) }
            }
        }
    }

    fun removeDownloadedPlaylist(playlistId: String, deleteAudioFiles: Boolean = true) {
        viewModelScope.launch(Dispatchers.IO) {
            database.removeDownloadedPlaylist(playlistId, deleteAudioFiles = deleteAudioFiles, context = app)
            refreshDownloads()
        }
    }

    fun clearAllDownloads() {
        viewModelScope.launch(Dispatchers.IO) {
            cancelPlaylistDownload()
            database.clearAllDownloads(app)
            refreshDownloads()
            _uiState.update { it.copy(isDownloaded = false) }
        }
    }

    private fun repairSavedSongsWithMissingArtists() {
        viewModelScope.launch(Dispatchers.IO) {
            val broken = database.getSongsWithMissingArtist(limit = 25)
            if (broken.isEmpty()) return@launch
            var repairedAny = false
            for (song in broken) {
                if (!isActive) break
                try {
                    val details = innerTube.getSongDetails(song.videoId) ?: continue
                    if (!InnerTubeClient.isMissingArtist(details.artists)) {
                        val merged = song.copy(
                            title = song.title.ifBlank { details.title },
                            artists = details.artists,
                            album = song.album ?: details.album,
                            duration = song.duration ?: details.duration,
                            durationSeconds = if (song.durationSeconds > 0) song.durationSeconds else details.durationSeconds,
                            thumbnailUrl = song.thumbnailUrl?.ifBlank { null } ?: details.thumbnailUrl
                        )
                        database.updateSongMetadata(merged)
                        repairedAny = true
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {}
            }
            if (repairedAny) {
                refreshLibrary()
                refreshDownloads()
                loadSearchHistory()
                refreshUsageMetrics()
            }
        }
    }

    private fun SongItem.toTrack(isLiked: Boolean, isDownloaded: Boolean = false): Track {
        val downloaded = database.isDownloaded(this.videoId)
        return Track.fromSongItem(this, isLiked = isLiked, isDownloaded = downloaded)
    }

    // --- APP UPDATE MANAGEMENT ---

    val updateState: StateFlow<UpdateUiState> = app.updateManager.state

    /**
     * Called whenever a new session starts (cold start or returning from background).
     * Resets dismiss flag so that if an update is available, the walkthrough popup
     * is shown every time the user opens a new session until the app is updated.
     */
    fun onNewSessionStarted() {
        _uiState.update { it.copy(isUpdateDialogDismissed = false) }
        checkForUpdate()
    }

    fun checkForUpdate(isManual: Boolean = false) {
        if (isManual) {
            _uiState.update { it.copy(isUpdateDialogDismissed = false) }
        }
        app.updateManager.checkForUpdate(isManual)
    }

    fun previewUpdateDialog() {
        _uiState.update { it.copy(isUpdateDialogDismissed = false) }
        app.updateManager.previewUpdate()
    }

    fun dismissUpdateDialog() {
        _uiState.update { it.copy(isUpdateDialogDismissed = true) }
    }

    fun downloadUpdate(release: GitHubRelease, apkAsset: GitHubAsset, context: Context) {
        app.updateManager.downloadUpdate(release, apkAsset, context)
    }

    fun cancelUpdateDownload() {
        app.updateManager.cancelDownload()
    }

    fun installUpdate(context: Context, apkFile: File) {
        app.updateManager.installApk(context, apkFile)
    }

    // --- SETTINGS NAVIGATION & CONTROLS ---

    fun openSettings() {
        _uiState.update { it.copy(showSettingsScreen = true, selectedPlaylist = null, showDownloadManager = false) }
    }

    fun closeSettings() {
        _uiState.update { it.copy(showSettingsScreen = false) }
    }

    fun toggleMasterDsp() {
        val current = _dspConfig.value
        updateDspConfig(current.copy(masterEnabled = !current.masterEnabled))
    }

    // --- KOI APPEARANCE, QUEUE & SYSTEM STATES ---

    fun setThemeMode(mode: KoiThemeMode) {
        appearancePrefs.edit().putString("theme_mode", mode.name).apply()
        _uiState.update { it.copy(themeMode = mode) }
    }

    fun setKoiAccent(accent: KoiAccent) {
        appearancePrefs.edit().putString("koi_accent", accent.name).apply()
        _uiState.update { it.copy(koiAccent = accent) }
    }

    fun playQueueIndex(index: Int) {
        playerEngine.playQueueIndex(index)
    }

    fun moveQueueTrack(fromIndex: Int, toIndex: Int) {
        playerEngine.moveQueueItem(fromIndex, toIndex)
    }

    fun playQueueTrackNext(index: Int) {
        val title = _uiState.value.queueTracks.getOrNull(index)?.title
        if (playerEngine.moveQueueItemToNext(index) && title != null) {
            showSnackbar("\"$title\" will play next")
        }
    }

    fun moveQueueTrackToEnd(index: Int) {
        val title = _uiState.value.queueTracks.getOrNull(index)?.title
        if (playerEngine.moveQueueItemToEnd(index) && title != null) {
            showSnackbar("Moved \"$title\" to end of queue")
        }
    }

    fun moveQueueTracksToNext(indices: Set<Int>) {
        val moved = playerEngine.moveQueueIndicesToNext(indices)
        if (moved > 0) {
            showSnackbar("$moved track${if (moved == 1) "" else "s"} moved to play next")
        }
    }

    fun removeFromQueue(index: Int) {
        val removed = playerEngine.removeFromQueue(index)
        if (removed != null) {
            showSnackbar(
                message = "Removed \"${removed.title}\" from queue",
                actionLabel = "Undo",
                onAction = { playerEngine.undoQueueChange() }
            )
        }
    }

    fun removeTracksFromQueue(indices: Set<Int>) {
        val removed = playerEngine.removeFromQueue(indices)
        if (removed.isNotEmpty()) {
            val count = removed.size
            showSnackbar(
                message = "Removed $count track${if (count == 1) "" else "s"} from queue",
                actionLabel = "Undo",
                onAction = { playerEngine.undoQueueChange() }
            )
        }
    }

    fun clearQueue() {
        val removedCount = playerEngine.clearUpcomingQueue()
        if (removedCount > 0) {
            showSnackbar(
                message = "Cleared $removedCount track${if (removedCount == 1) "" else "s"} from queue",
                actionLabel = "Undo",
                onAction = { playerEngine.undoQueueChange() }
            )
        }
    }

    fun addTracksToQueue(tracks: List<Track>) {
        if (tracks.isEmpty()) return
        val added = playerEngine.addToQueue(tracks.map { it.toSongItem() })
        if (added > 0) {
            showSnackbar("Added $added track${if (added == 1) "" else "s"} to queue")
        } else {
            showSnackbar("Already in upcoming queue")
        }
    }

    fun playTracksNext(tracks: List<Track>) {
        if (tracks.isEmpty()) return
        playerEngine.playNext(tracks.map { it.toSongItem() })
        val message = if (tracks.size == 1) {
            "Playing \"${tracks.first().title}\" next"
        } else {
            "Playing ${tracks.size} tracks next"
        }
        showSnackbar(message)
    }

    fun openAddToQueueSheet() {
        val seedSong = playerEngine.currentTrack.value ?: _uiState.value.currentTrack.toSongItem()
        if (_uiState.value.queueSuggestedTracks.isEmpty() && !_uiState.value.isLoadingQueueSuggestions) {
            refreshCurrentTrackVibeSuggestions(seedSong)
        }
        _uiState.update {
            it.copy(
                showAddToQueueSheet = true,
                queueSearchQuery = "",
                queueSearchResults = emptyList(),
                isSearchingForQueue = false
            )
        }
    }

    fun closeAddToQueueSheet() {
        queueSearchJob?.cancel()
        _uiState.update {
            it.copy(
                showAddToQueueSheet = false,
                queueSearchQuery = "",
                queueSearchResults = emptyList(),
                isSearchingForQueue = false
            )
        }
    }

    fun onQueueSearchQueryChanged(query: String) {
        _uiState.update { it.copy(queueSearchQuery = query) }
        queueSearchJob?.cancel()

        if (query.trim().isEmpty()) {
            _uiState.update { it.copy(queueSearchResults = emptyList(), isSearchingForQueue = false) }
            return
        }

        queueSearchJob = viewModelScope.launch {
            delay(350)
            _uiState.update { it.copy(isSearchingForQueue = true) }
            val songs = innerTube.searchSongs(query)
            val tracks = songs.map { it.toTrack(database.isLiked(it.videoId)) }
            _uiState.update { it.copy(queueSearchResults = tracks, isSearchingForQueue = false) }
        }
    }

    fun retryPlayback() {
        playerEngine.clearPlaybackError()
        playerEngine.retryCurrentTrack((_uiState.value.currentPositionSeconds * 1000f).toLong())
    }

    fun openFourStepOnboarding() {
        _uiState.update { it.copy(showFourStepOnboarding = true) }
    }

    fun closeFourStepOnboarding() {
        _uiState.update { it.copy(showFourStepOnboarding = false) }
    }

    fun openSystemStatesScreen() {
        _uiState.update { it.copy(showSystemStatesScreen = true) }
    }

    fun closeSystemStatesScreen() {
        _uiState.update { it.copy(showSystemStatesScreen = false) }
    }

    fun showSnackbar(
        message: String,
        actionLabel: String? = null,
        onAction: (() -> Unit)? = null
    ) {
        pendingSnackbarAction = onAction
        _uiState.update { it.copy(snackbarMessage = message, snackbarActionLabel = actionLabel) }
    }

    fun triggerSnackbarAction() {
        val action = pendingSnackbarAction
        pendingSnackbarAction = null
        dismissSnackbar()
        action?.invoke()
    }

    fun dismissSnackbar() {
        pendingSnackbarAction = null
        _uiState.update { it.copy(snackbarMessage = null, snackbarActionLabel = null) }
    }
}
