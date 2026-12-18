package com.zovera.tv.ui

import androidx.compose.animation.*
import androidx.compose.runtime.*
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.util.UnstableApi
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.navArgument
import com.zovera.tv.data.local.ContentType
import com.zovera.tv.data.local.PlaylistRepository
import com.zovera.tv.data.local.SearchFilter
import com.zovera.tv.data.localmedia.LocalMediaIds
import com.zovera.tv.data.model.Video
import com.zovera.tv.data.music.model.toMusicTrack
import com.zovera.tv.data.music.model.toVideo
import com.zovera.tv.data.shorts.queue.ShortsQueueSource
import com.zovera.tv.ui.components.layout.LocalFlowBottomInsets
import com.zovera.tv.ui.components.layout.navigation.FlowTab
import com.zovera.tv.ui.components.layout.navigation.MediaNavigator
import com.zovera.tv.ui.components.musicplayer.sheet.MusicPlayerSheetState
import com.zovera.tv.ui.components.settings.LocalNewSettings
import com.zovera.tv.ui.components.settings.SettingsDestination
import com.zovera.tv.ui.components.settings.SettingsTarget
import com.zovera.tv.ui.components.videoplayer.PlayerDraggableState
import com.zovera.tv.ui.screens.channel.ChannelScreen
import com.zovera.tv.ui.screens.equalizer.EqualizerScreen
import com.zovera.tv.ui.screens.history.HISTORY_FILTER_ARG
import com.zovera.tv.ui.screens.history.HISTORY_ROUTE_PATTERN
import com.zovera.tv.ui.screens.history.HistoryScreen
import com.zovera.tv.ui.screens.history.UNFINISHED_HISTORY_ROUTE
import com.zovera.tv.ui.screens.home.HomeScreen
import com.zovera.tv.ui.screens.home.HomeViewModel
import com.zovera.tv.ui.screens.library.LibraryScreen
import com.zovera.tv.ui.screens.music.sharedMusicPlayerViewModel
import com.zovera.tv.ui.screens.notifications.NotificationScreen
import com.zovera.tv.ui.screens.onboarding.OnboardingScreen
import com.zovera.tv.ui.screens.player.VideoPlayerViewModel
import com.zovera.tv.ui.screens.player.state.VideoPlayerUiState
import com.zovera.tv.ui.screens.playlists.PlaylistDetailScreen
import com.zovera.tv.ui.screens.playlists.PlaylistsScreen
import com.zovera.tv.ui.screens.recap.RecapRoutes
import com.zovera.tv.ui.screens.recap.RecapScreen
import com.zovera.tv.ui.screens.recap.story.RecapStoryScreen
import com.zovera.tv.ui.screens.search.MAX_SEARCH_DEPTH
import com.zovera.tv.ui.screens.search.SEARCH_DEPTH_ARG
import com.zovera.tv.ui.screens.search.SEARCH_FILTERS_ARG
import com.zovera.tv.ui.screens.search.SEARCH_QUERY_ARG
import com.zovera.tv.ui.screens.search.SEARCH_ROUTE_PATTERN
import com.zovera.tv.ui.screens.search.SearchScreen
import com.zovera.tv.ui.screens.search.searchRoute
import com.zovera.tv.ui.screens.settings.SettingsHost
import com.zovera.tv.ui.screens.settings.rememberNewSettings
import com.zovera.tv.ui.screens.settings.wellbeing.TIMES_UP_ROUTE
import com.zovera.tv.ui.screens.settings.wellbeing.TimesUpScreen
import com.zovera.tv.ui.screens.shorts.ShortsScreen
import com.zovera.tv.ui.screens.subscriptions.SubscriptionsScreen
import com.zovera.tv.ui.screens.update.UPDATE_ROUTE
import com.zovera.tv.ui.screens.update.UpdateScreen
import kotlinx.coroutines.flow.first

@UnstableApi
fun NavGraphBuilder.flowAppGraph(
    navController: NavHostController,
    mediaNavigator: MediaNavigator,
    currentRoute: MutableState<String>,
    playerSheetState: PlayerDraggableState,
    musicPlayerSheetState: MusicPlayerSheetState,
    homeViewModel: HomeViewModel,
    playerViewModel: VideoPlayerViewModel,
    playerUiStateResult: State<VideoPlayerUiState>,
    playerVisibleState: MutableState<Boolean>,
    disableShortsPlayer: Boolean = false,
    defaultStartRoute: String = "home",
    onMusicStarted: () -> Unit = {},
    openDownloads: () -> Unit = {},
    openLocalMedia: () -> Unit = {},
    searchExitTab: () -> FlowTab = { FlowTab.Home },
    searchIsTab: () -> Boolean = { false },
    showTopBarSearch: () -> Boolean = { true },
) {
    // Search over our catalogue, not over YouTube: one screen, one field, and
    // «مش موجود» when there is nothing to show.
    page("catalogue-search") {
        com.zovera.tv.ui.screens.catalogue.CatalogueSearchScreen(
            onOpen = { work -> navController.navigate("work/${java.net.URLEncoder.encode(work.id, "UTF-8")}") },
        )
    }

    // A title, and the player for it. The id is the work's own page address,
    // which is what the catalogue keys a work by.
    page("work/{workId}") { entry ->
        val raw = entry.arguments?.getString("workId").orEmpty()
        val url = runCatching { java.net.URLDecoder.decode(raw, "UTF-8") }.getOrDefault(raw)
        com.zovera.tv.ui.screens.catalogue.CatalogueTitleScreen(
            pageUrl = url,
            onBack = { navController.popBackStack() },
            onPlay = { work -> navController.navigate("play/${java.net.URLEncoder.encode(work.pageUrl, "UTF-8")}") },
        )
    }

    page("play/{workId}") { entry ->
        val raw = entry.arguments?.getString("workId").orEmpty()
        val url = runCatching { java.net.URLDecoder.decode(raw, "UTF-8") }.getOrDefault(raw)
        com.zovera.tv.ui.screens.catalogue.CataloguePlayerScreen(
            pageUrl = url,
            // Back leaves the film playing and takes him back to the page he
            // came from, which is where the mini player picks it up.
            onMinimise = { navController.popBackStack() },
        )
    }

    val openSearch: () -> Unit = { navController.navigate("catalogue-search") }

    // Kept, unused, so the old route still compiles while the new search settles.
    val legacyOpenSearch: () -> Unit = {
        // With a Search tab in the bar, the icon opens that tab, so Search keeps its state like any other tab.
        if (searchIsTab()) navController.navigateToTab(FlowTab.Search, defaultStartRoute) else navController.navigate("search")
    }

    // =============================================
    // ONBOARDING (First-time user experience)
    // =============================================
    page("onboarding") {
        OnboardingScreen(
            onComplete = {
                // Navigate to the selected default tab and clear the backstack so user can't go back to onboarding
                navController.navigate(defaultStartRoute) {
                    popUpTo("onboarding") { inclusive = true }
                }
            },
        )
    }

    page("home") {
        // Home is our catalogue now. Flow's feed, with its channels, chips and
        // impression engine, is not what this app shows, so the screen is ours
        // and Flow's feed is left where it is, unused, rather than adapted.
        com.zovera.tv.ui.screens.catalogue.CatalogueHomeScreen(
            onOpen = { work -> navController.navigate("work/${java.net.URLEncoder.encode(work.id, "UTF-8")}") },
            onSearch = openSearch,
            onSettings = { navController.navigate("settings") },
        )
    }

    page("legacy-home") {
        HomeScreen(
            onVideoClick = { video ->
                navController.openVideoOrShorts(video, disableShortsPlayer) {
                    playerViewModel.playVideo(it)
                }
            },
            onOpenPreview = { video, positionMs -> playerViewModel.playVideo(video, startPositionMs = positionMs) },
            onShortClick = { source ->
                navController.openShortsOrPlayer(source, disableShortsPlayer)
            },
            onSearchClick = openSearch,
            showSearchAction = showTopBarSearch(),
            onNavigateToHistory = {
                navController.navigate(UNFINISHED_HISTORY_ROUTE)
            },
            onOpenShortsFeed = {
                navController.openShorts(ShortsQueueSource.Feed)
            },
            onPlayMix = { videos, title -> playerViewModel.playPlaylist(videos, 0, title, false) },
            onOpenDownloads = openDownloads,
            viewModel = homeViewModel,
        )
    }

    page(UPDATE_ROUTE) {
        UpdateScreen(onClose = { navController.popBackStack() })
    }

    page(TIMES_UP_ROUTE) {
        TimesUpScreen(onClose = { navController.popBackStack() })
    }

    // Notifications Screen
    page("notifications") {
        NotificationScreen(
            onBackClick = { navController.popBackStack() },
            onNotificationClick = { videoId ->
                navController.navigateToPlayer(videoId)
            },
            onOpenSettings = {
                navController.navigate("settings?target=${SettingsTarget(SettingsDestination.NOTIFICATIONS).encode()}")
            },
        )
    }

    page(
        route = SHORTS_ROUTE_PATTERN,
        arguments =
            listOf(
                navArgument(SHORTS_ROUTE_ARG) {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
            ),
    ) { backStackEntry ->
        val source = ShortsQueueSource.decode(backStackEntry.arguments?.getString(SHORTS_ROUTE_ARG))
        val isRootTab = source == ShortsQueueSource.Feed
        ShortsScreen(
            source = source,
            bottomNavOverlayPadding = if (isRootTab) LocalFlowBottomInsets.current.barBottom else 0.dp,
            onBack = {
                navController.popBackStack()
            },
            onChannelClick = { channelId ->
                mediaNavigator.openChannel(channelId)
            },
            onSearch =
                if (isRootTab && showTopBarSearch()) {
                    { navController.navigate(searchRoute("", SearchFilter(contentType = ContentType.SHORTS), depth = 1)) }
                } else {
                    null
                },
        )
    }

    page("subscriptions") { backStackEntry ->
        val openMusic by backStackEntry.savedStateHandle
            .getStateFlow(OPEN_MUSIC_SUBSCRIPTIONS, false)
            .collectAsStateWithLifecycle()
        SubscriptionsScreen(
            openMusicSubscriptions = openMusic,
            onMusicSubscriptionsOpened = { backStackEntry.savedStateHandle[OPEN_MUSIC_SUBSCRIPTIONS] = false },
            onVideoClick = { video ->
                navController.openVideoOrShorts(video, disableShortsPlayer) {
                    playerViewModel.playVideo(it)
                }
            },
            onShortClick = { source ->
                navController.openShortsOrPlayer(source, disableShortsPlayer)
            },
            onChannelClick = { channel ->
                if (channel.isMusic && channel.id.isNotBlank()) {
                    mediaNavigator.openArtist(channel.id)
                } else {
                    mediaNavigator.openChannel(channel.url.ifBlank { channel.id })
                }
            },
            onOpenSearch = openSearch,
            showGlobalSearchAction = showTopBarSearch(),
        )
    }

    page("library") {
        val musicPlayerViewModel = sharedMusicPlayerViewModel()
        val downloadsSourceName =
            androidx.compose.ui.res.stringResource(
                com.zovera.tv.R.string.library_downloads_label,
            )
        LibraryScreen(
            onOpenRecap = { period -> navController.navigate(period?.let { RecapRoutes.story(it) } ?: RecapRoutes.stats()) },
            onNavigateToHistory = {
                navController.navigate("history")
            },
            onNavigateToPlaylists = { kind ->
                navController.navigate(if (kind == null) "playlists" else "playlists?kind=${kind.name}")
            },
            onNavigateToLikedVideos = {
                navController.navigate("playlist/${PlaylistRepository.LIKED_VIDEOS_ID}")
            },
            onNavigateToLikedMusic = {
                mediaNavigator.openMusicPlaylist(PlaylistRepository.LIKED_MUSIC_ID)
            },
            onNavigateToWatchLater = {
                navController.navigate("playlist/${PlaylistRepository.WATCH_LATER_ID}")
            },
            onNavigateToSavedShorts = {
                navController.navigate("savedShorts")
            },
            onNavigateToDownloads = openDownloads,
            onNavigateToLocalMedia = openLocalMedia,
            onNavigateToNotes = {
                navController.navigate("notes")
            },
            onManageData = {
                navController.navigate("settings")
            },
            onVideoClick = { video ->
                navController.openVideoOrShorts(video, disableShortsPlayer) { playerViewModel.playVideo(it) }
            },
            onMusicClick = { track, queue, sourceName ->
                musicPlayerViewModel.loadAndPlayTrack(track, queue, sourceName)
                onMusicStarted()
            },
            onPlaylistClick = { playlistId ->
                navController.navigate("playlist/$playlistId")
            },
            onMusicPlaylistClick = { playlistId ->
                mediaNavigator.openMusicPlaylist(playlistId)
            },
            onDownloadedVideoClick = { videos, index ->
                val videoList = videos.map { it.video }
                playerViewModel.playPlaylist(videoList, index, downloadsSourceName)
            },
            onDownloadedMusicClick = { tracks, index ->
                val musicTracks = tracks.map { it.track }
                val selectedTrack = musicTracks[index]
                musicPlayerViewModel.loadAndPlayTrack(selectedTrack, musicTracks, downloadsSourceName)
                onMusicStarted()
            },
            onSavedShortClick = { video ->
                navController.openShortsOrPlayer(ShortsQueueSource.Saved(video.id), disableShortsPlayer)
            },
        )
    }

    page(
        route = SEARCH_ROUTE_PATTERN,
        arguments =
            listOf(
                navArgument(SEARCH_QUERY_ARG) {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
                navArgument(SEARCH_FILTERS_ARG) {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
                navArgument(SEARCH_DEPTH_ARG) {
                    type = NavType.IntType
                    defaultValue = 1
                },
            ),
    ) { entry ->
        val depth = entry.arguments?.getInt(SEARCH_DEPTH_ARG) ?: 1
        // Search owns the whole screen, the way YouTube's does.
        SearchScreen(
            onNewSearch = { query, filters ->
                navController.navigate(searchRoute(query, filters, minOf(depth + 1, MAX_SEARCH_DEPTH))) {
                    if (depth >= MAX_SEARCH_DEPTH) popUpTo(entry.destination.id) { inclusive = true }
                }
            },
            onVideoClick = { video ->
                navController.openVideoOrShorts(video, disableShortsPlayer) { playerViewModel.playVideo(it) }
            },
            onShortsQueue = { source ->
                navController.openShortsOrPlayer(source, disableShortsPlayer)
            },
            onChannelClick = { channel ->
                mediaNavigator.openChannel(channel.url.ifBlank { channel.id })
            },
            onPlaylistClick = { playlist ->
                navController.navigate("playlist/${playlist.id}")
            },
            onBack = {
                // As the opening tab Search has nothing under it, and Home may be hidden (#1697).
                if (navController.previousBackStackEntry != null) {
                    navController.popBackStack()
                } else {
                    navController.navigateToTab(searchExitTab(), defaultStartRoute)
                }
            },
        )
    }

    page(EQUALIZER_ROUTE) {
        CompositionLocalProvider(LocalNewSettings provides rememberNewSettings()) {
            EqualizerScreen(onBack = { navController.popBackStack() })
        }
    }

    page("categories") {
        com.zovera.tv.ui.screens.categories.CategoriesScreen(
            onVideoClick = { video ->
                navController.openVideoOrShorts(video, disableShortsPlayer) { playerViewModel.playVideo(it) }
            },
            onShortClick = { videoId ->
                navController.openShortsOrPlayer(ShortsQueueSource.SeededFeed(videoId), disableShortsPlayer)
            },
            onPlaylistClick = { playlistId ->
                navController.navigate("playlist/$playlistId")
            },
        )
    }

    page(
        route = "settings?target={target}",
        arguments =
            listOf(
                navArgument("target") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
            ),
    ) { backStackEntry ->
        SettingsHost(
            start = SettingsTarget.decode(backStackEntry.arguments?.getString("target")),
            onExit = { navController.popBackStack() },
            onOpenDonations = { navController.navigate("donations") },
            onOpenRecap = { navController.navigate(RecapRoutes.stats()) },
            onOpenUpdate = { navController.navigate(UPDATE_ROUTE) },
        )
    }

    page(
        route = RecapRoutes.STATS,
        arguments =
            listOf(
                navArgument(RecapRoutes.ARG_PERIOD) {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
            ),
    ) { backStackEntry ->
        RecapScreen(
            onBack = { navController.popBackStack() },
            onPlayStory = { period, source -> navController.navigate(RecapRoutes.story(period, source)) },
            startAt = RecapRoutes.decode(backStackEntry.arguments?.getString(RecapRoutes.ARG_PERIOD)),
        )
    }

    page(
        route = RecapRoutes.STORY,
        arguments =
            listOf(
                navArgument(RecapRoutes.ARG_PERIOD) { type = NavType.StringType },
                navArgument(RecapRoutes.ARG_SOURCE) {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
            ),
    ) { backStackEntry ->
        val period = RecapRoutes.decode(backStackEntry.arguments?.getString(RecapRoutes.ARG_PERIOD))
        if (period == null) {
            LaunchedEffect(Unit) { navController.popBackStack() }
        } else {
            RecapStoryScreen(
                period = period,
                source = RecapRoutes.decodeSource(backStackEntry.arguments?.getString(RecapRoutes.ARG_SOURCE)),
                onClose = { navController.popBackStack() },
            )
        }
    }

    page("donations") {
        com.zovera.tv.ui.screens.settings.about.DonationsScreen(
            onNavigateBack = { navController.popBackStack() },
        )
    }

    page(
        route = "channel?url={channelUrl}",
        arguments = listOf(navArgument("channelUrl") { type = NavType.StringType }),
    ) { backStackEntry ->
        val channelUrl =
            backStackEntry.arguments?.getString("channelUrl")?.let {
                java.net.URLDecoder.decode(it, "UTF-8")
            } ?: ""

        ChannelScreen(
            channelUrl = channelUrl,
            onVideoClick = { video ->
                navController.openVideoOrShorts(video, disableShortsPlayer) { playerViewModel.playVideo(it) }
            },
            onChannelClick = { channelId ->
                mediaNavigator.openChannel(channelId)
            },
            onShortClick = { videoId, sortIndex ->
                navController.openShortsOrPlayer(
                    ShortsQueueSource.Channel(channelUrl = channelUrl, startVideoId = videoId, sortIndex = sortIndex),
                    disableShortsPlayer,
                )
            },
            onPlaylistClick = { playlistId ->
                navController.navigate("playlist/$playlistId")
            },
            onBackClick = { navController.popBackStack() },
        )
    }

    // History Screen
    page(
        route = HISTORY_ROUTE_PATTERN,
        arguments =
            listOf(
                navArgument(HISTORY_FILTER_ARG) {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
            ),
    ) {
        val musicPlayerViewModel = sharedMusicPlayerViewModel()
        HistoryScreen(
            onVideoClick = { track ->
                val deviceFile = LocalMediaIds.videoUri(track.videoId)
                if (deviceFile != null) {
                    val video =
                        com.zovera.tv.data.model.Video(
                            id = track.videoId,
                            title = track.title,
                            channelName = track.artist,
                            channelId = "",
                            thumbnailUrl = deviceFile.toString(),
                            duration = track.duration,
                            viewCount = 0,
                            uploadDate = "",
                        )
                    playerViewModel.playLocalVideo(video, deviceFile.toString())
                } else {
                    playerViewModel.playVideo(track.toVideo())
                }
            },
            onShortsQueue = { source ->
                navController.openShortsOrPlayer(source, disableShortsPlayer)
            },
            onMusicClick = { track, queue ->
                musicPlayerViewModel.loadAndPlayTrack(track, queue, "History")
                onMusicStarted()
            },
            onBackClick = { navController.popBackStack() },
        )
    }

    // Playlists Screen
    page(
        route = "playlists?kind={kind}",
        arguments =
            listOf(
                navArgument("kind") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
            ),
    ) { backStackEntry ->
        val fixedKind =
            backStackEntry.arguments?.getString("kind")?.let { name ->
                com.zovera.tv.ui.components.shared.MediaKind.entries
                    .firstOrNull { it.name == name }
            }
        PlaylistsScreen(
            fixedKind = fixedKind,
            onBackClick = { navController.popBackStack() },
            onVideoPlaylistClick = { playlist ->
                navController.navigate("playlist/${playlist.id}")
            },
            onMusicPlaylistClick = { playlist ->
                mediaNavigator.openMusicPlaylist(playlist.id)
            },
            onPlayPlaylist = { playlist ->
                navController.navigate(widgetPlaylistRoute(playlist.id, shuffle = false))
            },
        )
    }

    // Playlist Detail Screen
    page(
        "playlist/{playlistId}",
        arguments = listOf(navArgument("playlistId") { type = NavType.StringType }),
    ) { _ ->
        val musicPlayerViewModel = sharedMusicPlayerViewModel()
        PlaylistDetailScreen(
            onNavigateBack = { navController.popBackStack() },
            onPlayPlaylist = { videos, index, shuffle, title, more ->
                val start = videos[index]
                if (start.isMusic) {
                    // A YouTube Music playlist plays in the music player, like any other song list.
                    val tracks = videos.filter { it.isMusic }.map { it.toMusicTrack() }
                    musicPlayerViewModel.loadAndPlayTrack(start.toMusicTrack(), tracks, title)
                    onMusicStarted()
                } else {
                    playerViewModel.playPlaylist(videos, index, title, shuffle, more)
                }
            },
        )
    }

    // Saved Shorts Grid
    page("savedShorts") {
        com.zovera.tv.ui.screens.library.SavedShortsGridScreen(
            onBackClick = { navController.popBackStack() },
            onVideoClick = { videoId ->
                navController.openShortsOrPlayer(ShortsQueueSource.Saved(videoId), disableShortsPlayer)
            },
        )
    }

    page("notes") {
        com.zovera.tv.ui.screens.notes.NotesScreen(
            onBackClick = { navController.popBackStack() },
            onPlay = { video, startPositionMs -> playerViewModel.playVideo(video, startPositionMs = startPositionMs) },
        )
    }

    downloadsRoutes(navController, mediaNavigator, playerViewModel, onMusicStarted)

    localMediaRoutes(navController, playerViewModel, onMusicStarted)

    postRoutes(navController, mediaNavigator)

    musicRoutes(navController, mediaNavigator, currentRoute, playerViewModel, defaultStartRoute, onMusicStarted)

    widgetPlaybackRoutes(navController, defaultStartRoute, playerViewModel, onMusicStarted)

    linkPlaybackRoutes(
        navController = navController,
        playerViewModel = playerViewModel,
        playerUiStateResult = playerUiStateResult,
        playerSheetState = playerSheetState,
        playerVisibleState = playerVisibleState,
        defaultStartRoute = defaultStartRoute,
        onMusicStarted = onMusicStarted,
    )
}
