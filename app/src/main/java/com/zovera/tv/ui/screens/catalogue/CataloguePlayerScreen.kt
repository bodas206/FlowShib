/*
 * Copyright (C) 2025-2026 Flow | A-EDev
 *
 * This file is part of Flow (https://github.com/A-EDev/Flow).
 */

package com.zovera.tv.ui.screens.catalogue

import android.app.Activity
import android.content.pm.ActivityInfo
import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.FullscreenExit
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.PlayerView
import com.zovera.tv.data.providers.Catalog
import com.zovera.tv.data.providers.CatalogueFeed
import com.zovera.tv.data.providers.EpisodeRef
import com.zovera.tv.data.providers.Unwrap
import com.zovera.tv.data.providers.Work

/**
 * The player: the film fills the screen, its episodes sit under it, and leaving
 * the screen does not stop it.
 *
 * Fullscreen is a real toggle: the system bars go, the screen turns to landscape
 * and comes back the way it was. Back does not kill the film either, it shrinks
 * it to the mini player, which is the behaviour he asked for.
 */
@OptIn(UnstableApi::class)
@Composable
fun CataloguePlayerScreen(
    pageUrl: String,
    modifier: Modifier = Modifier,
    onMinimise: () -> Unit = {},
) {
    val context = LocalContext.current
    val activity = context as? Activity
    var fullscreen by remember { mutableStateOf(false) }
    var episodeRefs by remember(pageUrl) { mutableStateOf<List<EpisodeRef>>(emptyList()) }
    var episodeKey by remember(pageUrl) { mutableIntStateOf(0) }

    val resolved by produceState<PlayState>(PlayState.Loading, pageUrl, episodeKey) {
        value = runCatching {
            val feed = CatalogueFeed.latest()
            feed.firstOrNull { it.pageUrl == pageUrl || it.id == pageUrl }
                ?: Catalog.open(sourceOf(pageUrl), pageUrl)
        }.getOrNull()?.let { work ->
            if (work.kind == Work.Kind.SERIES && episodeRefs.isEmpty()) {
                episodeRefs = runCatching { Catalog.episodes(work) }.getOrDefault(emptyList())
            }
            val chosen = episodeRefs.getOrNull(episodeKey)
            val candidates = runCatching {
                if (chosen == null) Catalog.streams(work).candidates
                else Catalog.streamsFor(work, listOf(chosen)).candidates
            }.getOrDefault(emptyList())
            val playable = candidates.filter { it.unwrap is Unwrap.None }
            if (playable.isEmpty()) PlayState.Failed else PlayState.Ready(work.title, pageUrl, playable)
        } ?: PlayState.Failed
    }

    // Hand the chosen stream to the one player in the app.
    DisposableEffect(resolved) {
        val ready = resolved as? PlayState.Ready
        if (ready != null) {
            PlaybackHost.play(
                context,
                PlaybackHost.NowPlaying(ready.title, ready.pageUrl, ready.candidates.first()),
            )
        }
        onDispose { }
    }

    // Fullscreen: bars away, landscape, and both undone on the way out.
    DisposableEffect(fullscreen) {
        val window = activity?.window
        if (window != null) {
            val controller = WindowCompat.getInsetsController(window, window.decorView)
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            if (fullscreen) {
                controller.hide(WindowInsetsCompat.Type.systemBars())
                activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            } else {
                controller.show(WindowInsetsCompat.Type.systemBars())
                activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
        }
        onDispose {
            if (window != null) {
                WindowCompat.getInsetsController(window, window.decorView)
                    .show(WindowInsetsCompat.Type.systemBars())
                activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
        }
    }

    BackHandler {
        if (fullscreen) fullscreen = false else onMinimise()
    }

    Box(modifier.fillMaxSize().background(Color.Black)) {
        when (val current = resolved) {
            PlayState.Loading -> CircularProgressIndicator(color = Color.White, modifier = Modifier.align(Alignment.Center))
            PlayState.Failed -> Text(
                "مش شغال",
                color = Color.White,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.align(Alignment.Center).padding(16.dp),
            )
            is PlayState.Ready -> {
                val engine = remember { PlaybackHost.engine(context) }
                AndroidView(
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            player = engine
                            useController = true
                            setShowNextButton(false)
                            setShowPreviousButton(false)
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT,
                            )
                        }
                    },
                    modifier = Modifier.fillMaxSize(),
                )
                if (!fullscreen && episodeRefs.isNotEmpty()) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.align(Alignment.BottomCenter).background(Color.Black.copy(alpha = 0.7f)),
                    ) {
                        itemsIndexed(episodeRefs) { index, ref ->
                            FilterChip(
                                selected = index == episodeKey,
                                onClick = { episodeKey = index },
                                label = {
                                    Text(
                                        if (ref.number > 0) "الحلقة ${ref.number}" else "الحلقة ${index + 1}",
                                        style = MaterialTheme.typography.labelMedium,
                                    )
                                },
                            )
                        }
                    }
                }
                IconButton(
                    onClick = { fullscreen = !fullscreen },
                    modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
                ) {
                    Icon(
                        if (fullscreen) Icons.Outlined.FullscreenExit else Icons.Outlined.Fullscreen,
                        contentDescription = null,
                        tint = Color.White,
                    )
                }
            }
        }
    }
}

private sealed interface PlayState {
    data object Loading : PlayState
    data object Failed : PlayState
    data class Ready(
        val title: String,
        val pageUrl: String,
        val candidates: List<com.zovera.tv.data.providers.StreamCandidate>,
    ) : PlayState
}
