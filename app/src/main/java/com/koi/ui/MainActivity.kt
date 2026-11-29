package com.koi.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.content.IntentCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.koi.backend.audio.SpatialMode
import com.koi.backend.player.PlaybackService
import com.koi.backend.profile.UserProfileManager
import com.koi.backend.update.UpdateUiState
import com.koi.ui.components.AddSongsToPlaylistSheet
import com.koi.ui.components.AddToQueueSheet
import com.koi.ui.components.DownloadQualitySheet
import com.koi.ui.components.EditPlaylistDialog
import com.koi.ui.components.EightDAudioStudioSheet
import com.koi.ui.components.EightDProfileSelectorSheet
import com.koi.ui.components.EqualizerProfilesSheet
import com.koi.ui.components.GameMechanicsTutorialOverlay
import com.koi.ui.components.InitialUsernameDialog
import com.koi.ui.components.KoiBottomNavBar
import com.koi.ui.components.KoiOnboardingScreen
import com.koi.ui.components.KoiPillSnackbar
import com.koi.ui.components.KoiSplashOverlay
import com.koi.ui.components.KoiSwimmingLoader
import com.koi.ui.components.KoiSystemStatesScreen
import com.koi.ui.components.NowPlayingFullScreenSheet
import com.koi.ui.components.NowPlayingMiniBar
import com.koi.ui.components.QrScannerSheet
import com.koi.ui.components.SharePlaylistQrSheet
import com.koi.ui.components.SleepTimerSheet
import com.koi.ui.components.StreamingQualitySheet
import com.koi.ui.components.TutorialTarget
import com.koi.ui.components.UpdateAvailableDialog
import com.koi.ui.model.NavigationTab
import com.koi.ui.model.Playlist
import com.koi.ui.model.SearchHistoryType
import com.koi.ui.model.Track
import com.koi.ui.screens.ArtistProfileScreen
import com.koi.ui.screens.DownloadManagerScreen
import com.koi.ui.screens.HomeScreen
import com.koi.ui.screens.LibraryScreen
import com.koi.ui.screens.PlaylistDetailScreen
import com.koi.ui.screens.ProfileScreen
import com.koi.ui.screens.SearchScreen
import com.koi.ui.screens.SettingsScreen
import com.koi.ui.theme.KoiSpacing
import com.koi.ui.theme.KoiTheme
import com.koi.ui.theme.KoiTypeTokens
import com.koi.ui.theme.rememberPrefersReducedMotion
import com.koi.ui.viewmodel.PlaybackViewModel
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    private val playbackViewModel: PlaybackViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Request runtime notification permission for background media playback controls on Android 13+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1001)
            }
        }

        // Initialize background media playback service
        try {
            val serviceIntent = Intent(this, PlaybackService::class.java)
            startService(serviceIntent)
        } catch (e: Exception) {
            Log.w("MainActivity", "Failed to start PlaybackService", e)
        }

        handleCustomIntent(intent)

        setContent {
            val uiState by playbackViewModel.uiState.collectAsState()
            KoiTheme(
                themeMode = uiState.themeMode,
                accent = uiState.koiAccent
            ) {
                KoiApp(viewModel = playbackViewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleCustomIntent(intent)
    }

    private fun handleCustomIntent(intent: Intent?) {
        if (intent == null) return
        if (intent.getBooleanExtra("koi_handled", false)) return

        if (intent.getBooleanExtra("demo_update", false)) {
            playbackViewModel.previewUpdateDialog()
        }
        if (intent.getBooleanExtra("demo_tutorial", false)) {
            UserProfileManager.resetTutorial(this)
            playbackViewModel.startOnboardingTutorial()
        }

        when (intent.action) {
            Intent.ACTION_VIEW -> {
                val uri = intent.data
                if (uri != null) {
                    playbackViewModel.importPlaylistFromQrString(uri.toString())
                    intent.putExtra("koi_handled", true)
                }
            }
            Intent.ACTION_SEND -> {
                if (intent.type?.startsWith("image/") == true) {
                    val sharedUri = IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
                        ?: intent.clipData?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.uri
                    if (sharedUri != null) {
                        playbackViewModel.importPlaylistFromImageUri(sharedUri)
                        intent.putExtra("koi_handled", true)
                    }
                }
            }
        }
    }
}

@Composable
fun KoiApp(
    viewModel: PlaybackViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val usageMetrics by viewModel.usageMetrics.collectAsState()
    val dspConfig by viewModel.dspConfig.collectAsState()
    val customPresets by viewModel.customPresets.collectAsState()
    val rotationAngleDegrees by viewModel.rotationAngleDegrees.collectAsState()
    val spectrumBands by viewModel.spectrumBands.collectAsState()
    val updateState by viewModel.updateState.collectAsState()
    val colors = KoiTheme.colors
    val currentContext = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var tutorialTargetBounds by remember { mutableStateOf(mapOf<TutorialTarget, Rect>()) }

    // Screen 01 Midnight Koi Splash reveal on cold start
    val reducedMotion = rememberPrefersReducedMotion()
    var showSplash by remember { mutableStateOf(true) }
    LaunchedEffect(reducedMotion) {
        delay(if (reducedMotion) 350L else 850L)
        showSplash = false
    }

    // Track active foreground session start
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_START) {
                viewModel.onNewSessionStarted()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Auto-dismiss transient Koi pill snackbar
    LaunchedEffect(uiState.snackbarMessage) {
        if (uiState.snackbarMessage != null) {
            delay(3200L)
            viewModel.dismissSnackbar()
        }
    }

    // Back Stack Handling
    BackHandler(enabled = uiState.showFourStepOnboarding) {
        viewModel.closeFourStepOnboarding()
    }
    BackHandler(enabled = uiState.showSystemStatesScreen) {
        viewModel.closeSystemStatesScreen()
    }
    BackHandler(enabled = uiState.showQrScanner) {
        viewModel.closeQrScanner()
    }
    BackHandler(enabled = uiState.playlistToShareQr != null) {
        viewModel.closeSharePlaylistQr()
    }
    BackHandler(enabled = uiState.showAddToQueueSheet) {
        viewModel.closeAddToQueueSheet()
    }
    BackHandler(enabled = uiState.showAddSongsSheet) {
        viewModel.closeAddSongsSheet()
    }
    BackHandler(enabled = uiState.showEqualizerSheet) {
        viewModel.closeEqualizerSheet()
    }
    BackHandler(enabled = uiState.showSleepTimerDialog) {
        viewModel.closeSleepTimerDialog()
    }
    BackHandler(enabled = uiState.showProfileSelectorSheet) {
        viewModel.closeProfileSelectorSheet()
    }
    BackHandler(enabled = uiState.showEightDStudioSheet) {
        viewModel.closeEightDStudioSheet()
    }
    BackHandler(
        enabled = uiState.isFullScreenPlayerExpanded &&
            !uiState.showEightDStudioSheet &&
            !uiState.showEqualizerSheet &&
            !uiState.showProfileSelectorSheet &&
            !uiState.showAddToQueueSheet
    ) {
        viewModel.closeFullScreenPlayer()
    }
    BackHandler(
        enabled = uiState.selectedPlaylist != null &&
            !uiState.isFullScreenPlayerExpanded &&
            !uiState.showEightDStudioSheet &&
            !uiState.showEqualizerSheet &&
            !uiState.showProfileSelectorSheet
    ) {
        viewModel.closePlaylist()
    }
    BackHandler(
        enabled = uiState.showDownloadManager &&
            uiState.selectedPlaylist == null &&
            !uiState.isFullScreenPlayerExpanded
    ) {
        viewModel.closeDownloadManager()
    }
    BackHandler(
        enabled = uiState.showSettingsScreen &&
            !uiState.isFullScreenPlayerExpanded &&
            !uiState.showEqualizerSheet &&
            !uiState.showEightDStudioSheet
    ) {
        viewModel.closeSettings()
    }
    BackHandler(
        enabled = (uiState.artistStack.isNotEmpty() || uiState.currentArtistProfile != null) &&
            uiState.selectedPlaylist == null &&
            !uiState.isFullScreenPlayerExpanded &&
            !uiState.showSettingsScreen &&
            !uiState.showDownloadManager
    ) {
        viewModel.popArtistProfile()
    }
    BackHandler(
        enabled = uiState.selectedTab == NavigationTab.PROFILE &&
            uiState.selectedPlaylist == null &&
            !uiState.isFullScreenPlayerExpanded &&
            !uiState.showSettingsScreen
    ) {
        viewModel.selectTab(NavigationTab.SETTINGS)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.surface)
    ) {
        // Main Navigation & Sub-screen Content
        if (uiState.showSystemStatesScreen) {
            KoiSystemStatesScreen(
                onBackClick = { viewModel.closeSystemStatesScreen() },
                onOpenDownloads = {
                    viewModel.closeSystemStatesScreen()
                    viewModel.openDownloadManager()
                },
                onRetryPlayback = { viewModel.retryPlayback() }
            )
        } else if (uiState.showDownloadManager && uiState.selectedPlaylist == null) {
            DownloadManagerScreen(
                downloadedSongs = uiState.downloadedSongs,
                downloadedPlaylists = uiState.downloadedPlaylists,
                activeDownload = uiState.activeDownload,
                totalSizeBytes = uiState.totalDownloadSizeBytes,
                currentTrackId = uiState.currentTrack.id,
                isPlaying = uiState.isPlaying,
                onBackClick = { viewModel.closeDownloadManager() },
                onTrackClick = { track, queue -> viewModel.playTrack(track, queue) },
                onPlayPlaylist = { pl ->
                    if (pl.tracks.isNotEmpty()) viewModel.playTrack(pl.tracks.first(), pl.tracks)
                },
                onPlaylistClick = { pl -> viewModel.openPlaylist(pl) },
                onDeleteSong = { track -> viewModel.deleteDownloadedSong(track) },
                onDeletePlaylist = { pl -> viewModel.removeDownloadedPlaylist(pl.id) },
                onCancelActiveDownload = { viewModel.cancelPlaylistDownload() },
                onClearAllDownloads = { viewModel.clearAllDownloads() },
                onToggleLike = { track -> viewModel.toggleLike(track) }
            )
        } else if (uiState.selectedPlaylist != null) {
            val selectedPlaylist = uiState.selectedPlaylist!!
            val isPlaylistDownloaded = uiState.downloadedPlaylistIds.contains(selectedPlaylist.id)
            PlaylistDetailScreen(
                playlist = selectedPlaylist,
                isLoading = uiState.isLoadingPlaylist,
                isDownloadedPlaylist = isPlaylistDownloaded,
                downloadedTrackIds = uiState.downloadedSongIds,
                currentTrackId = uiState.currentTrack.id,
                isPlaying = uiState.isPlaying,
                onBackClick = { viewModel.closePlaylist() },
                onPlayAllClick = { tracks ->
                    if (tracks.isNotEmpty()) viewModel.playTrack(tracks.first(), tracks)
                },
                onShuffleClick = { tracks ->
                    viewModel.playShuffled(tracks)
                },
                onTrackClick = { track, queue -> viewModel.playTrack(track, queue) },
                onToggleLikeTrack = { track -> viewModel.toggleLike(track) },
                onMoreTrackClick = { track -> viewModel.openAddToPlaylistDialog(track) },
                onAddSongsClick = { viewModel.openAddSongsSheet() },
                onEditPlaylistClick = { viewModel.openEditPlaylistDialog(selectedPlaylist) },
                onShareQrClick = { viewModel.openSharePlaylistQr(selectedPlaylist) },
                onDownloadPlaylistClick = { viewModel.requestDownloadPlaylist(selectedPlaylist) },
                onRemoveTracks = { trackIds ->
                    viewModel.removeTracksFromPlaylist(selectedPlaylist.id, trackIds)
                },
                onSaveAlbumToLibrary = {
                    viewModel.addAlbumAsPlaylist(selectedPlaylist)
                    viewModel.showSnackbar("Saved \"${selectedPlaylist.title}\" to library")
                },
                onArtistClick = { creator ->
                    viewModel.closePlaylist()
                    viewModel.selectTab(NavigationTab.SEARCH)
                    viewModel.onSearchQueryChanged(creator)
                }
            )
        } else if (uiState.artistStack.isNotEmpty() || uiState.currentArtistProfile != null || uiState.isLoadingArtistProfile) {
            val isFollowed = uiState.currentArtistProfile?.let {
                uiState.followedArtistIds.contains(it.id)
            } ?: false
            ArtistProfileScreen(
                artistProfile = uiState.currentArtistProfile,
                isLoading = uiState.isLoadingArtistProfile,
                isFollowed = isFollowed,
                currentTrackId = uiState.currentTrack.id,
                isPlaying = uiState.isPlaying,
                onBackClick = { viewModel.popArtistProfile() },
                onToggleFollowClick = {
                    uiState.currentArtistProfile?.let { profile ->
                        viewModel.toggleFollowArtist(
                            profile.id,
                            profile.name,
                            profile.avatarThumbnailUrl ?: profile.headerThumbnailUrl
                        )
                    }
                },
                onPlayAllClick = { songs -> viewModel.playArtistTopSongs(songs) },
                onShuffleClick = { songs -> viewModel.playArtistTopSongsShuffled(songs) },
                onSongClick = { song, queue ->
                    val idx = queue.indexOfFirst { it.videoId == song.videoId }.coerceAtLeast(0)
                    viewModel.playArtistTopSongs(queue, idx)
                },
                onLikeSongClick = { track -> viewModel.toggleLike(track) },
                onMoreSongClick = { track -> viewModel.openAddToPlaylistDialog(track) },
                onAlbumClick = { album ->
                    viewModel.openAlbum(album, uiState.currentArtistProfile?.name ?: "")
                },
                onSingleClick = { single ->
                    viewModel.openAlbum(single, uiState.currentArtistProfile?.name ?: "")
                },
                onPlaylistClick = { pl -> viewModel.openSearchPlaylist(pl) },
                onSimilarArtistClick = { artist -> viewModel.openArtistProfile(artist.id) }
            )
        } else if (uiState.showSettingsScreen || uiState.selectedTab == NavigationTab.SETTINGS) {
            SettingsScreen(
                updateState = updateState,
                dspConfig = dspConfig,
                usageMetrics = usageMetrics,
                sleepTimerRemainingSeconds = uiState.sleepTimerRemainingSeconds,
                streamingQuality = uiState.preferredStreamingQuality,
                username = uiState.username,
                themeMode = uiState.themeMode,
                koiAccent = uiState.koiAccent,
                showBackButton = uiState.showSettingsScreen,
                onBackClick = { viewModel.closeSettings() },
                onSelectThemeMode = { viewModel.setThemeMode(it) },
                onSelectKoiAccent = { viewModel.setKoiAccent(it) },
                onSelectSpatialMode = { viewModel.setSpatialMode(it) },
                onToggleMasterDsp = { viewModel.toggleMasterDsp() },
                onOpenEqualizer = { viewModel.openEqualizerSheet(fromSettings = true) },
                onOpenSurroundStudio = { viewModel.openEightDStudioSheet() },
                onOpenProfileSelector = { viewModel.openProfileSelectorSheet() },
                onResetProfile = { viewModel.resetProfile(it) },
                onSetSleepTimer = { viewModel.setSleepTimer(it) },
                onOpenSleepTimer = { viewModel.openSleepTimerDialog() },
                onOpenStreamingQualitySheet = { viewModel.openStreamingQualitySheet() },
                onClearCacheClick = {
                    viewModel.clearCache()
                    viewModel.showSnackbar("Cleared temporary cache")
                },
                onCheckForUpdate = { viewModel.checkForUpdate(isManual = true) },
                onPreviewUpdate = { viewModel.previewUpdateDialog() },
                onReplayTutorial = { viewModel.startOnboardingTutorial() },
                onDownloadUpdate = { release, asset -> viewModel.downloadUpdate(release, asset, currentContext) },
                onCancelDownload = { viewModel.cancelUpdateDownload() },
                onInstallUpdate = { apk -> viewModel.installUpdate(currentContext, apk) },
                onOpenProfile = {
                    viewModel.closeSettings()
                    viewModel.selectTab(NavigationTab.PROFILE)
                },
                onOpenDownloads = { viewModel.openDownloadManager() },
                onOpenFourStepOnboarding = { viewModel.openFourStepOnboarding() },
                onOpenSystemStates = { viewModel.openSystemStatesScreen() },
                onTargetPositioned = { target, rect ->
                    tutorialTargetBounds = tutorialTargetBounds + (target to rect)
                }
            )
        } else {
            AnimatedContent(
                targetState = uiState.selectedTab,
                transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                label = "mainTabContent"
            ) { tab ->
                when (tab) {
                    NavigationTab.HOME -> {
                        HomeScreen(
                            username = uiState.username,
                            currentTrack = uiState.currentTrack,
                            isPlaying = uiState.isPlaying,
                            spatialMode = dspConfig.spatialMode,
                            isOnline = uiState.isOnline,
                            playbackError = uiState.playbackError,
                            recentlyPlayed = uiState.recentlyPlayed,
                            recentTracks = uiState.recentTracks,
                            favoriteTracks = uiState.favoriteTracks,
                            madeForYou = uiState.madeForYou,
                            soundStations = uiState.soundStations,
                            discoveryFeed = uiState.discoveryFeed,
                            sleepTimerRemainingSeconds = uiState.sleepTimerRemainingSeconds,
                            onResumeCurrentClick = { viewModel.togglePlayPause() },
                            onOpenFullPlayer = { viewModel.openFullScreenPlayer() },
                            onTrackClick = { track, queue -> viewModel.playTrack(track, queue) },
                            onToggleLike = { track -> viewModel.toggleLike(track) },
                            onMoreTrackClick = { track -> viewModel.openAddToPlaylistDialog(track) },
                            onPlaylistClick = { playlist ->
                                if (!uiState.showOnboardingTutorial) {
                                    viewModel.openPlaylist(playlist)
                                }
                            },
                            onAlbumClick = { album ->
                                viewModel.openPlaylist(
                                    Playlist(
                                        id = album.id,
                                        title = album.title,
                                        creator = album.artist,
                                        thumbnailUrl = album.thumbnailUrl,
                                        trackCount = album.trackCount,
                                        isAlbum = true
                                    )
                                )
                            },
                            onStationClick = { station -> viewModel.playStation(station) },
                            onOpenAudioStudio = { viewModel.openEightDStudioSheet() },
                            onCycleSpatialMode = { viewModel.cycleSpatialMode() },
                            onOpenProfile = { viewModel.selectTab(NavigationTab.PROFILE) },
                            onOpenDownloads = { viewModel.openDownloadManager() },
                            onRetryPlayback = { viewModel.retryPlayback() },
                            onOpenSleepTimer = { viewModel.openSleepTimerDialog() },
                            onTargetPositioned = { target, rect ->
                                tutorialTargetBounds = tutorialTargetBounds + (target to rect)
                            }
                        )
                    }

                    NavigationTab.SEARCH -> {
                        SearchScreen(
                            searchQuery = uiState.searchQuery,
                            onQueryChanged = { viewModel.onSearchQueryChanged(it) },
                            searchResults = uiState.searchResults,
                            comprehensiveResult = uiState.comprehensiveSearchResult,
                            artistResults = uiState.artistFilterResults,
                            playlistResults = uiState.playlistFilterResults,
                            selectedFilter = uiState.searchFilter,
                            onFilterSelected = { viewModel.setSearchFilter(it) },
                            categories = uiState.categories,
                            searchHistory = uiState.searchHistory,
                            isSearching = uiState.isSearching,
                            currentTrackId = uiState.currentTrack.id,
                            onTrackClick = { track, _ ->
                                viewModel.addTrackToSearchHistory(track)
                                viewModel.playSearchedTrack(track)
                            },
                            onArtistClick = { artist ->
                                viewModel.addArtistToSearchHistory(artist)
                                viewModel.openArtistProfile(artist.id)
                            },
                            onPlaylistClick = { pl ->
                                viewModel.addPlaylistToSearchHistory(pl)
                                viewModel.openSearchPlaylist(pl)
                            },
                            onHistoryItemClick = { entry ->
                                when (entry.type) {
                                    SearchHistoryType.TRACK -> entry.track?.let {
                                        viewModel.addTrackToSearchHistory(it)
                                        viewModel.playSearchedTrack(it)
                                    }
                                    SearchHistoryType.QUERY -> entry.query?.let {
                                        viewModel.addQueryToSearchHistory(it)
                                        viewModel.onSearchQueryChanged(it)
                                    }
                                    SearchHistoryType.ARTIST -> entry.artist?.let {
                                        viewModel.addArtistToSearchHistory(it)
                                        viewModel.openArtistProfile(it.id)
                                    }
                                    SearchHistoryType.PLAYLIST -> entry.playlist?.let {
                                        viewModel.addPlaylistToSearchHistory(it)
                                        viewModel.openSearchPlaylist(it)
                                    }
                                }
                            },
                            onRemoveHistoryItem = { viewModel.removeSearchHistoryItem(it) },
                            onClearSearchHistory = { viewModel.clearSearchHistory() },
                            onCategoryClick = { cat -> viewModel.onSearchQueryChanged(cat.searchQuery) },
                            onLikeTrackClick = { track -> viewModel.toggleLike(track) },
                            onMoreTrackClick = { track -> viewModel.openAddToPlaylistDialog(track) },
                            onQuerySubmitted = { viewModel.addQueryToSearchHistory(it) },
                            similarAnchor = uiState.searchSimilarAnchor,
                            similarTracks = uiState.searchSimilarTracks,
                            isLoadingSimilar = uiState.isLoadingSearchSimilar,
                            onBuildVibeQueueClick = { anchor -> viewModel.buildSimilarVibeQueue(anchor) },
                            onTargetPositioned = { target, rect ->
                                tutorialTargetBounds = tutorialTargetBounds + (target to rect)
                            }
                        )
                    }

                    NavigationTab.YOUR_LIBRARY -> {
                        LibraryScreen(
                            playlists = uiState.libraryPlaylists,
                            favoriteTracks = uiState.favoriteTracks,
                            recentTracks = uiState.recentTracks,
                            downloadedSongs = uiState.downloadedSongs,
                            downloadedPlaylistIds = uiState.downloadedPlaylistIds,
                            currentTrackId = uiState.currentTrack.id,
                            onPlaylistClick = { viewModel.openPlaylist(it) },
                            onShareQrClick = { viewModel.openSharePlaylistQr(it) },
                            onCreatePlaylistClick = { viewModel.openCreatePlaylistDialog() },
                            onScanQrClick = { viewModel.openQrScanner() },
                            onOpenDownloadsClick = { viewModel.openDownloadManager() },
                            onTrackClick = { track, queue -> viewModel.playTrack(track, queue) },
                            onToggleLike = { viewModel.toggleLike(it) },
                            onAddSelectedToQueue = { selected ->
                                viewModel.addTracksToQueue(selected)
                            },
                            onMoreTrackClick = { viewModel.openAddToPlaylistDialog(it) },
                            onTargetPositioned = { target, rect ->
                                tutorialTargetBounds = tutorialTargetBounds + (target to rect)
                            }
                        )
                    }

                    NavigationTab.PROFILE -> {
                        ProfileScreen(
                            userName = uiState.username,
                            usageMetrics = usageMetrics,
                            sleepTimerRemainingSeconds = uiState.sleepTimerRemainingSeconds,
                            isPlaying = uiState.isPlaying,
                            onClearCacheClick = { viewModel.clearCache() },
                            onRefreshMetricsClick = { viewModel.refreshUsageMetrics() },
                            onSetSleepTimer = { viewModel.setSleepTimer(it) },
                            onOpenSleepTimer = { viewModel.openSleepTimerDialog() },
                            onUpdateUsername = { viewModel.updateUsername(it) },
                            onBackClick = { viewModel.selectTab(NavigationTab.HOME) }
                        )
                    }

                    NavigationTab.SETTINGS -> {
                        // Handled cleanly in outer branch
                    }
                }
            }
        }

        // Bottom Dock: Pill Snackbar + Floating Mini-Player + 4-Tab KoiBottomNavBar
        val hideBottomDock = uiState.isFullScreenPlayerExpanded ||
            uiState.showSystemStatesScreen ||
            uiState.showFourStepOnboarding

        if (!hideBottomDock) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
            ) {
                AnimatedVisibility(
                    visible = uiState.snackbarMessage != null,
                    enter = slideInVertically { it } + fadeIn(),
                    exit = slideOutVertically { it } + fadeOut()
                ) {
                    uiState.snackbarMessage?.let { msg ->
                        KoiPillSnackbar(
                            message = msg,
                            actionLabel = uiState.snackbarActionLabel,
                            onAction = if (uiState.snackbarActionLabel != null) {
                                { viewModel.triggerSnackbarAction() }
                            } else null,
                            onDismiss = { viewModel.dismissSnackbar() },
                            modifier = Modifier
                                .padding(horizontal = KoiSpacing.PageMargin)
                                .padding(bottom = 8.dp)
                        )
                    }
                }

                val isMiniBarVisible = !uiState.isMiniBarDismissed &&
                    !uiState.showSettingsScreen &&
                    !uiState.showDownloadManager &&
                    uiState.selectedTab != NavigationTab.SETTINGS

                AnimatedVisibility(
                    visible = isMiniBarVisible,
                    enter = slideInVertically { it } + fadeIn(),
                    exit = slideOutVertically { it } + fadeOut()
                ) {
                    val progressFraction = remember(uiState.currentPositionSeconds, uiState.currentTrack.durationSeconds) {
                        val total = uiState.currentTrack.durationSeconds.toFloat().coerceAtLeast(1f)
                        (uiState.currentPositionSeconds / total).coerceIn(0f, 1f)
                    }
                    NowPlayingMiniBar(
                        track = uiState.currentTrack,
                        isPlaying = uiState.isPlaying,
                        progress = progressFraction,
                        onTogglePlayPause = { viewModel.togglePlayPause() },
                        onTap = { viewModel.openFullScreenPlayer() },
                        onToggleLike = { viewModel.toggleLike() },
                        onDismiss = { viewModel.dismissMiniBar() },
                        modifier = Modifier
                            .padding(bottom = 8.dp)
                            .onGloballyPositioned { coords ->
                                tutorialTargetBounds = tutorialTargetBounds + (TutorialTarget.MINI_PLAYER_AND_VINYL to coords.boundsInRoot())
                            }
                    )
                }

                KoiBottomNavBar(
                    currentTab = uiState.selectedTab,
                    onTabSelected = { tab ->
                        viewModel.closeSettings()
                        viewModel.closeDownloadManager()
                        viewModel.closePlaylist()
                        viewModel.selectTab(tab)
                    }
                )
            }
        }

        // Expandable Full-Screen Now Playing Sheet Modal
        val isEightDActive = dspConfig.spatialMode != SpatialMode.OFF &&
            dspConfig.is8dEnabled &&
            dspConfig.masterEnabled &&
            !dspConfig.abBypass
        val eightDLabel = if (dspConfig.spatialMode == SpatialMode.MODE_16D) "16D" else "8D"
        val activeProfileName = if (isEightDActive) dspConfig.activeProfile.label else ""

        AnimatedVisibility(
            visible = uiState.isFullScreenPlayerExpanded,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
        ) {
            NowPlayingFullScreenSheet(
                track = uiState.currentTrack,
                isPlaying = uiState.isPlaying,
                isBuffering = uiState.isBuffering,
                isFindingLyrics = uiState.isFindingLyrics,
                currentPositionSeconds = uiState.currentPositionSeconds,
                isShuffleActive = uiState.isShuffleActive,
                isRepeatActive = uiState.isRepeatActive,
                onCloseClick = { viewModel.closeFullScreenPlayer() },
                onPlayPauseClick = { viewModel.togglePlayPause() },
                onSkipNextClick = { viewModel.skipNext() },
                onSkipPrevClick = { viewModel.skipPrevious() },
                onEqClick = { viewModel.openEqualizerSheet(fromSettings = false) },
                onShuffleClick = { viewModel.toggleShuffle() },
                onRepeatClick = { viewModel.toggleRepeat() },
                onSeek = { viewModel.seekTo(it) },
                isDownloaded = uiState.isDownloaded,
                isDownloading = uiState.activeDownload.isDownloading &&
                    uiState.activeDownload.currentItemTitle == uiState.currentTrack.title,
                downloadProgressFraction = uiState.activeDownload.progressFraction,
                isEightDActive = isEightDActive,
                eightDLabel = eightDLabel,
                activeProfileName = activeProfileName,
                isEqActive = dspConfig.eqEnabled && !dspConfig.abBypass,
                onDownloadClick = { viewModel.toggleDownload(uiState.currentTrack) },
                onEightDClick = { viewModel.cycleSpatialMode() },
                onEightDLongClick = { viewModel.openProfileSelectorSheet() },
                onAddToPlaylistClick = { viewModel.openAddToPlaylistDialog(uiState.currentTrack) },
                onToggleLikeClick = { viewModel.toggleLike() },
                sleepTimerRemainingSeconds = uiState.sleepTimerRemainingSeconds,
                onOpenSleepTimer = { viewModel.openSleepTimerDialog() },
                queueTracks = uiState.queueTracks,
                queueEntryIds = uiState.queueEntryIds,
                queueIndex = uiState.queueIndex,
                onQueueTrackClick = { idx -> viewModel.playQueueIndex(idx) },
                onRemoveQueueTrack = { idx -> viewModel.removeFromQueue(idx) },
                onRemoveQueueTracks = { indices -> viewModel.removeTracksFromQueue(indices) },
                onMoveQueueTrack = { fromIdx, toIdx -> viewModel.moveQueueTrack(fromIdx, toIdx) },
                onPlayQueueTrackNext = { idx -> viewModel.playQueueTrackNext(idx) },
                onMoveQueueTrackToEnd = { idx -> viewModel.moveQueueTrackToEnd(idx) },
                onMoveQueueTracksToNext = { indices -> viewModel.moveQueueTracksToNext(indices) },
                onReshuffleQueueClick = { viewModel.reshuffleQueue() },
                isBuildingVibeQueue = uiState.isBuildingVibeQueue,
                onBuildVibeQueueClick = { viewModel.buildSimilarVibeQueue() },
                onOpenAddToQueueClick = { viewModel.openAddToQueueSheet() },
                onQueueTrackMoreOptions = { track -> viewModel.openAddToPlaylistDialog(track) },
                onToggleQueueTrackLike = { track -> viewModel.toggleLike(track) },
                onClearQueueClick = { viewModel.clearQueue() },
                snackbarMessage = uiState.snackbarMessage,
                snackbarActionLabel = uiState.snackbarActionLabel,
                onSnackbarAction = { viewModel.triggerSnackbarAction() },
                onDismissSnackbar = { viewModel.dismissSnackbar() }
            )
        }

        // Modals & Bottom Sheets
        if (uiState.showProfileSelectorSheet) {
            EightDProfileSelectorSheet(
                activeProfile = dspConfig.activeProfile,
                spatialMode = dspConfig.spatialMode,
                onSelectSpatialMode = { viewModel.setSpatialMode(it) },
                onProfileSelect = { viewModel.selectProfile(it) },
                onResetProfile = { viewModel.resetProfile(it) },
                onOpenEqualizer = {
                    viewModel.closeProfileSelectorSheet()
                    viewModel.openEqualizerSheet(fromSettings = false)
                },
                onClose = { viewModel.closeProfileSelectorSheet() }
            )
        }

        if (uiState.showEightDStudioSheet) {
            EightDAudioStudioSheet(
                dspConfig = dspConfig,
                rotationAngleDegrees = rotationAngleDegrees,
                spectrumBands = spectrumBands,
                sleepTimerRemainingSeconds = uiState.sleepTimerRemainingSeconds,
                onConfigChange = { viewModel.updateDspConfig(it) },
                onSelectSpatialMode = { viewModel.setSpatialMode(it) },
                onProfileSelect = { viewModel.selectProfile(it) },
                onResetProfile = { viewModel.resetProfile(it) },
                onResetToFlat = { viewModel.resetToFlat() },
                onOpenEqualizer = {
                    viewModel.closeEightDStudioSheet()
                    viewModel.openEqualizerSheet(fromSettings = false)
                },
                onSetSleepTimer = { viewModel.setSleepTimer(it) },
                onOpenSleepTimer = {
                    viewModel.closeEightDStudioSheet()
                    viewModel.openSleepTimerDialog()
                },
                onClose = { viewModel.closeEightDStudioSheet() }
            )
        }

        if (uiState.showSleepTimerDialog) {
            SleepTimerSheet(
                remainingSeconds = uiState.sleepTimerRemainingSeconds,
                totalTimerSeconds = uiState.sleepTimerTotalSeconds,
                lastConfiguredSeconds = uiState.lastSleepTimerSeconds,
                onSetTimerSeconds = { secs -> viewModel.setSleepTimerSeconds(secs) },
                onDismiss = { viewModel.closeSleepTimerDialog() }
            )
        }

        if (uiState.showEqualizerSheet) {
            EqualizerProfilesSheet(
                dspConfig = dspConfig,
                selectedPreset = uiState.selectedEqPreset,
                spectrumBands = spectrumBands,
                customPresets = customPresets,
                onSelectPreset = { viewModel.selectEqPreset(it) },
                onProfileSelect = { viewModel.selectProfile(it) },
                onSaveCustomPreset = { name -> viewModel.saveCustomPreset(name) },
                onDeleteCustomPreset = { name -> viewModel.deleteCustomPreset(name) },
                onResetEqualizer = { viewModel.resetEqualizerAndTone() },
                onConfigChange = { viewModel.updateDspConfig(it) },
                onDismiss = { viewModel.closeEqualizerSheet() }
            )
        }

        if (uiState.showAddToQueueSheet) {
            val upcomingIds = remember(uiState.queueTracks, uiState.queueIndex) {
                uiState.queueTracks.drop(uiState.queueIndex + 1).map { it.id }.toSet()
            }
            val suggestedQueueTracks = remember(
                uiState.queueSuggestedTracks,
                uiState.isLoadingQueueSuggestions,
                uiState.discoveryFeed,
                uiState.recentTracks,
                uiState.favoriteTracks
            ) {
                when {
                    uiState.queueSuggestedTracks.isNotEmpty() -> uiState.queueSuggestedTracks
                    uiState.isLoadingQueueSuggestions -> emptyList()
                    else -> (uiState.discoveryFeed + uiState.recentTracks + uiState.favoriteTracks)
                        .distinctBy { it.id }
                        .take(24)
                }
            }
            AddToQueueSheet(
                upcomingTrackIds = upcomingIds,
                searchQuery = uiState.queueSearchQuery,
                searchResults = uiState.queueSearchResults,
                isSearching = uiState.isSearchingForQueue,
                suggestedTracks = suggestedQueueTracks,
                favoriteTracks = uiState.favoriteTracks,
                recentTracks = uiState.recentTracks,
                downloadedTracks = uiState.downloadedSongs,
                currentTrackTitle = uiState.currentTrack.title,
                isLoadingSuggestions = uiState.isLoadingQueueSuggestions,
                onQueueAllSuggested = {
                    val toAdd = suggestedQueueTracks.filter { it.id !in upcomingIds }
                    if (toAdd.isNotEmpty()) {
                        viewModel.addTracksToQueue(toAdd)
                    }
                },
                onQueryChange = { viewModel.onQueueSearchQueryChanged(it) },
                onPlayNext = { track -> viewModel.playTracksNext(listOf(track)) },
                onAddToQueue = { track -> viewModel.addTracksToQueue(listOf(track)) },
                onDismiss = { viewModel.closeAddToQueueSheet() }
            )
        }

        if (uiState.showAddSongsSheet && uiState.selectedPlaylist != null) {
            AddSongsToPlaylistSheet(
                playlist = uiState.selectedPlaylist!!,
                searchQuery = uiState.playlistSearchQuery,
                searchResults = uiState.playlistSearchResults,
                isSearching = uiState.isSearchingForPlaylist,
                suggestedTracks = uiState.discoveryFeed.take(12),
                onQueryChange = { viewModel.onPlaylistSearchQueryChanged(it) },
                onAddTrack = { track ->
                    if (uiState.selectedPlaylist!!.isLikedSongs) {
                        viewModel.toggleLike(track)
                    } else {
                        viewModel.addTrackToPlaylist(uiState.selectedPlaylist!!.id, track)
                    }
                },
                onRemoveTrack = { track ->
                    if (uiState.selectedPlaylist!!.isLikedSongs) {
                        viewModel.toggleLike(track)
                    } else {
                        viewModel.removeTrackFromPlaylist(uiState.selectedPlaylist!!.id, track)
                    }
                },
                onDismiss = { viewModel.closeAddSongsSheet() }
            )
        }

        if (uiState.showCreatePlaylistDialog) {
            CreatePlaylistDialog(
                onDismiss = { viewModel.closeCreatePlaylistDialog() },
                onCreate = { title ->
                    viewModel.createPlaylist(title)
                    viewModel.showSnackbar("Created pond playlist \"$title\"")
                }
            )
        }

        if (uiState.showEditPlaylistDialog && uiState.playlistToEdit != null) {
            EditPlaylistDialog(
                playlist = uiState.playlistToEdit!!,
                onDismiss = { viewModel.closeEditPlaylistDialog() },
                onSave = { newTitle, newDesc, newCoverUri ->
                    viewModel.updatePlaylistDetails(
                        uiState.playlistToEdit!!.id,
                        newTitle,
                        newDesc,
                        newCoverUri
                    )
                    viewModel.closeEditPlaylistDialog()
                }
            )
        }

        if (uiState.showDownloadOptionsSheet &&
            (uiState.downloadOptionsTargetTrack != null || uiState.downloadOptionsTargetPlaylist != null)
        ) {
            DownloadQualitySheet(
                track = uiState.downloadOptionsTargetTrack,
                playlist = uiState.downloadOptionsTargetPlaylist,
                initialFormat = uiState.preferredDownloadFormat,
                initialQuality = uiState.preferredDownloadQuality,
                onDismiss = { viewModel.closeDownloadOptionsSheet() },
                onConfirmDownload = { fmt, quality -> viewModel.confirmDownload(fmt, quality) }
            )
        }

        if (uiState.showStreamingQualitySheet) {
            StreamingQualitySheet(
                currentQuality = uiState.preferredStreamingQuality,
                currentNetworkCoverage = uiState.networkCoverageLevel,
                activeTier = uiState.activeStreamingTier,
                onDismiss = { viewModel.closeStreamingQualitySheet() },
                onConfirmQuality = { quality -> viewModel.setStreamingQuality(quality) }
            )
        }

        uiState.trackForPlaylistMenu?.let { trackToAdd ->
            TrackOptionsModalDialog(
                track = trackToAdd,
                currentPlaylist = uiState.selectedPlaylist,
                playlists = uiState.libraryPlaylists.filter { !it.isLikedSongs },
                onDismiss = { viewModel.closeAddToPlaylistDialog() },
                onDownload = {
                    viewModel.closeAddToPlaylistDialog()
                    viewModel.requestDownloadTrack(trackToAdd)
                },
                onPlayNext = {
                    viewModel.closeAddToPlaylistDialog()
                    viewModel.playTracksNext(listOf(trackToAdd))
                },
                onAddToQueue = {
                    viewModel.closeAddToPlaylistDialog()
                    viewModel.addTracksToQueue(listOf(trackToAdd))
                },
                onStartVibeRadio = {
                    viewModel.closeAddToPlaylistDialog()
                    viewModel.buildSimilarVibeQueue(trackToAdd)
                },
                onRemoveFromCurrentPlaylist = { playlist ->
                    viewModel.closeAddToPlaylistDialog()
                    viewModel.removeTrackFromPlaylist(playlist.id, trackToAdd)
                    viewModel.showSnackbar("Removed from ${playlist.title}")
                },
                onSelectPlaylist = { playlist ->
                    viewModel.addTrackToPlaylist(playlist.id, trackToAdd)
                    viewModel.closeAddToPlaylistDialog()
                    viewModel.showSnackbar("Added to ${playlist.title}")
                },
                onCreateAndAdd = { newTitle ->
                    viewModel.createPlaylistAndAddTrack(newTitle, trackToAdd)
                    viewModel.closeAddToPlaylistDialog()
                    viewModel.showSnackbar("Created \"$newTitle\"")
                }
            )
        }

        if (uiState.showInitialUsernameDialog) {
            InitialUsernameDialog(
                onConfirm = { username -> viewModel.submitInitialUsername(username) },
                onDismiss = { viewModel.skipInitialUsername() }
            )
        }

        val isUpdateActive = updateState is UpdateUiState.UpdateAvailable ||
            updateState is UpdateUiState.Downloading ||
            updateState is UpdateUiState.ReadyToInstall
        if (isUpdateActive &&
            !uiState.isUpdateDialogDismissed &&
            !uiState.showInitialUsernameDialog &&
            !uiState.showOnboardingTutorial &&
            !uiState.showFourStepOnboarding
        ) {
            UpdateAvailableDialog(
                updateState = updateState,
                onUpdate = { release, asset -> viewModel.downloadUpdate(release, asset, currentContext) },
                onCancelDownload = { viewModel.cancelUpdateDownload() },
                onInstallUpdate = { apkFile -> viewModel.installUpdate(currentContext, apkFile) },
                onLater = { viewModel.dismissUpdateDialog() }
            )
        }

        uiState.playlistToShareQr?.let { playlistToShare ->
            SharePlaylistQrSheet(
                playlist = playlistToShare,
                onDismiss = { viewModel.closeSharePlaylistQr() }
            )
        }

        if (uiState.showQrScanner) {
            QrScannerSheet(
                isImportingImage = uiState.isImportingPlaylistQr,
                onQrCodeScanned = { rawQr -> viewModel.importPlaylistFromQrString(rawQr) },
                onImportImageUri = { uri -> viewModel.importPlaylistFromImageUri(uri) },
                onDismiss = { viewModel.closeQrScanner() }
            )
        }

        if (uiState.isImportingPlaylistQr && !uiState.showQrScanner) {
            Dialog(onDismissRequest = {}) {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = colors.surfaceContainerHigh,
                    border = BorderStroke(1.dp, colors.outline)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        KoiSwimmingLoader()
                        Text(
                            text = "Importing Koi playlist...",
                            style = KoiTypeTokens.TitleMd,
                            color = colors.onSurface
                        )
                    }
                }
            }
        }

        if (uiState.showOnboardingTutorial &&
            !uiState.showInitialUsernameDialog &&
            !uiState.showQrScanner &&
            uiState.playlistToShareQr == null &&
            !uiState.showFourStepOnboarding &&
            !uiState.isFullScreenPlayerExpanded &&
            !uiState.showEightDStudioSheet &&
            !uiState.showEqualizerSheet &&
            !uiState.showSleepTimerDialog &&
            !uiState.showProfileSelectorSheet &&
            !uiState.showAddToQueueSheet &&
            !uiState.showCreatePlaylistDialog &&
            !uiState.showEditPlaylistDialog &&
            !uiState.showStreamingQualitySheet &&
            !uiState.showSystemStatesScreen &&
            !uiState.showDownloadManager &&
            uiState.selectedPlaylist == null
        ) {
            GameMechanicsTutorialOverlay(
                currentStep = uiState.onboardingTutorialStep,
                username = uiState.username,
                targetBoundsMap = tutorialTargetBounds,
                onNextStep = { viewModel.nextTutorialStep() },
                onComplete = { viewModel.completeOnboardingTutorial() },
                onSkip = { viewModel.completeOnboardingTutorial() }
            )
        }

        // Stitch Screen 02: 4-Step Interactive Pond Walkthrough
        if (uiState.showFourStepOnboarding) {
            KoiOnboardingScreen(
                onFinish = { viewModel.closeFourStepOnboarding() }
            )
        }

        // Stitch Screen 01: Nocturnal Koi Splash Overlay
        AnimatedVisibility(
            visible = showSplash,
            enter = fadeIn(tween(150)),
            exit = fadeOut(tween(380))
        ) {
            KoiSplashOverlay()
        }
    }
}

@Composable
private fun CreatePlaylistDialog(
    onDismiss: () -> Unit,
    onCreate: (String) -> Unit
) {
    val colors = KoiTheme.colors
    var playlistName by remember { mutableStateOf("") }
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(32.dp),
            color = colors.surfaceContainerHigh,
            border = BorderStroke(1.dp, colors.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "新しい池",
                    style = KoiTypeTokens.JpAccent,
                    color = colors.subtleGold
                )
                Text(
                    text = "New playlist",
                    style = KoiTypeTokens.HeadlineMd,
                    color = colors.onSurface
                )
                OutlinedTextField(
                    value = playlistName,
                    onValueChange = { playlistName = it },
                    singleLine = true,
                    label = { Text("Playlist name", style = KoiTypeTokens.LabelMd) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.primary,
                        unfocusedBorderColor = colors.outline,
                        focusedTextColor = colors.onSurface,
                        unfocusedTextColor = colors.onSurface,
                        focusedLabelColor = colors.primary,
                        unfocusedLabelColor = colors.onSurfaceVariant,
                        cursorColor = colors.primary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text("Cancel", style = KoiTypeTokens.LabelLg, color = colors.onSurfaceVariant)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { if (playlistName.isNotBlank()) onCreate(playlistName.trim()) },
                        enabled = playlistName.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.primary,
                            contentColor = colors.onPrimary
                        ),
                        shape = CircleShape,
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text("Create", style = KoiTypeTokens.LabelLg)
                    }
                }
            }
        }
    }
}

@Composable
private fun TrackOptionsModalDialog(
    track: Track,
    currentPlaylist: Playlist?,
    playlists: List<Playlist>,
    onDismiss: () -> Unit,
    onDownload: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onStartVibeRadio: () -> Unit = {},
    onRemoveFromCurrentPlaylist: (Playlist) -> Unit,
    onSelectPlaylist: (Playlist) -> Unit,
    onCreateAndAdd: (String) -> Unit
) {
    val colors = KoiTheme.colors
    var isCreating by remember(track.id) { mutableStateOf(false) }
    var newName by remember(track.id) { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(32.dp),
            color = colors.surfaceContainerHigh,
            border = BorderStroke(1.dp, colors.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (isCreating) "New playlist" else track.title,
                    style = KoiTypeTokens.HeadlineMd,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = track.artist,
                    style = KoiTypeTokens.BodyMd,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (isCreating) {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        singleLine = true,
                        label = { Text("Playlist name", style = KoiTypeTokens.LabelMd) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.primary,
                            unfocusedBorderColor = colors.outline,
                            focusedTextColor = colors.onSurface,
                            unfocusedTextColor = colors.onSurface,
                            cursorColor = colors.primary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { isCreating = false }) {
                            Text("Back", style = KoiTypeTokens.LabelLg, color = colors.onSurfaceVariant)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = { if (newName.isNotBlank()) onCreateAndAdd(newName.trim()) },
                            enabled = newName.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.primary,
                                contentColor = colors.onPrimary
                            ),
                            shape = CircleShape
                        ) {
                            Text("Create & add", style = KoiTypeTokens.LabelLg)
                        }
                    }
                } else {
                    HorizontalDivider(thickness = 0.5.dp, color = colors.outline)

                    OptionRow(
                        iconRes = R.drawable.ic_play,
                        label = "Play next",
                        onClick = onPlayNext
                    )
                    OptionRow(
                        iconRes = R.drawable.ic_queue,
                        label = "Add to queue",
                        onClick = onAddToQueue
                    )
                    OptionRow(
                        iconRes = R.drawable.ic_soundwave,
                        label = "Play similar vibe queue",
                        onClick = onStartVibeRadio
                    )
                    OptionRow(
                        iconRes = R.drawable.ic_download,
                        label = if (track.isDownloaded) "Downloaded offline" else "Download offline",
                        onClick = onDownload
                    )
                    if (currentPlaylist != null && !currentPlaylist.isLikedSongs && !currentPlaylist.isAlbum) {
                        OptionRow(
                            iconRes = R.drawable.ic_trash,
                            label = "Remove from \"${currentPlaylist.title}\"",
                            tintSecondary = true,
                            onClick = { onRemoveFromCurrentPlaylist(currentPlaylist) }
                        )
                    }
                    OptionRow(
                        iconRes = R.drawable.ic_plus,
                        label = "Create new playlist & add",
                        onClick = { isCreating = true }
                    )

                    if (playlists.isNotEmpty()) {
                        HorizontalDivider(thickness = 0.5.dp, color = colors.outline)
                        Text(
                            text = "Add to playlist",
                            style = KoiTypeTokens.LabelMd,
                            color = colors.subtleGold
                        )
                        LazyColumn(
                            modifier = Modifier.heightIn(max = 200.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            items(playlists, key = { it.id }) { pl ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 46.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { onSelectPlaylist(pl) }
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = pl.title,
                                        style = KoiTypeTokens.TitleMd,
                                        color = colors.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "${pl.trackCount}",
                                        style = KoiTypeTokens.LabelMd,
                                        color = colors.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(
                            onClick = onDismiss,
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Text("Close", style = KoiTypeTokens.LabelLg, color = colors.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OptionRow(
    iconRes: Int,
    label: String,
    tintSecondary: Boolean = false,
    onClick: () -> Unit
) {
    val colors = KoiTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(id = iconRes),
            contentDescription = null,
            tint = if (tintSecondary) colors.secondary else colors.primary,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = label,
            style = KoiTypeTokens.TitleMd,
            color = if (tintSecondary) colors.secondary else colors.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
