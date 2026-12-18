/*
 * Copyright (C) 2025-2026 Flow | A-EDev
 *
 * This file is part of Flow (https://github.com/A-EDev/Flow).
 */

package com.zovera.tv.ui.screens.catalogue

import android.view.ViewGroup
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.ui.PlayerView
import com.zovera.tv.data.providers.Catalog
import com.zovera.tv.data.providers.EpisodeRef
import com.zovera.tv.data.providers.CatalogueFeed
import com.zovera.tv.data.providers.StreamCandidate
import com.zovera.tv.data.providers.Unwrap
import com.zovera.tv.data.providers.Work

/**
 * The player for one work.
 *
 * It walks the candidates in the order the catalogue ranked them and plays the
 * first one it can. A candidate that needs its head decrypted is skipped rather
 * than played wrong: a stream that starts and then breaks is worse on screen
 * than a source that simply is not offered yet.
 */
@OptIn(UnstableApi::class)
@Composable
fun CataloguePlayerScreen(
    pageUrl: String,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var episodeRefs by remember(pageUrl) { androidx.compose.runtime.mutableStateOf<List<EpisodeRef>>(emptyList()) }
    var episodeKey by remember(pageUrl) { androidx.compose.runtime.mutableIntStateOf(0) }
    val resolved by produceState<PlayState>(PlayState.Loading, pageUrl, episodeKey) {
        value = runCatching {
            val feed = CatalogueFeed.latest()
            feed.firstOrNull { it.pageUrl == pageUrl || it.id == pageUrl }
                ?: Catalog.open(sourceOf(pageUrl), pageUrl)
        }.getOrNull()?.let { work ->
            // A series plays its first episode; a film plays itself. Either way the
            // candidates come from the same call, so the player has one path.
            if (work.kind == Work.Kind.SERIES && episodeRefs.isEmpty()) {
                episodeRefs = runCatching { Catalog.episodes(work) }.getOrDefault(emptyList())
            }
            val chosen = episodeRefs.getOrNull(episodeKey)
            val candidates = runCatching {
                if (chosen == null) Catalog.streams(work).candidates else Catalog.streamsFor(work, listOf(chosen)).candidates
            }.getOrDefault(emptyList())
            // Every candidate that can be played as it is, in the catalogue's
            // order. One dead host is not a dead title: the player moves to the
            // next one before it gives up.
            val playable = candidates.filter { it.unwrap is Unwrap.None }
            if (playable.isEmpty()) PlayState.Failed else PlayState.Ready(playable)
        } ?: PlayState.Failed
    }

    val player = remember {
        ExoPlayer.Builder(context).build()
    }
    DisposableEffect(Unit) {
        onDispose { player.release() }
    }

    Column(modifier.fillMaxSize().background(Color.Black)) {
      Box(Modifier.fillMaxWidth().weight(1f), Alignment.Center) {
        when (val current = resolved) {
            PlayState.Loading -> CircularProgressIndicator(color = Color.White)
            PlayState.Failed -> Text(
                "مش شغال",
                color = Color.White,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(16.dp),
            )
            is PlayState.Ready -> {
                var index by remember(current) { androidx.compose.runtime.mutableIntStateOf(0) }
                val candidate = current.candidates.getOrNull(index)
                if (candidate == null) {
                    Text("مش شغال", color = Color.White, style = MaterialTheme.typography.titleMedium)
                    return@Box
                }
                DisposableEffect(candidate.url) {
                    val headers = buildMap {
                        if (candidate.referer.isNotBlank()) put("Referer", candidate.referer)
                        if (candidate.origin.isNotBlank()) put("Origin", candidate.origin)
                    }
                    val factory = DefaultHttpDataSource.Factory()
                        .setDefaultRequestProperties(headers)
                        .setUserAgent("Mozilla/5.0")
                    val mediaSource =
                        if (candidate.hls) {
                            HlsMediaSource.Factory(factory).createMediaSource(MediaItem.fromUri(candidate.url))
                        } else {
                            ProgressiveMediaSource.Factory(factory).createMediaSource(MediaItem.fromUri(candidate.url))
                        }
                    val listener = object : androidx.media3.common.Player.Listener {
                        override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                            // This host refused or broke: try the next source for
                            // the same title rather than showing a dead screen.
                            index += 1
                        }
                    }
                    player.addListener(listener)
                    player.setMediaSource(mediaSource)
                    player.prepare()
                    player.playWhenReady = true
                    onDispose {
                        player.removeListener(listener)
                        player.stop()
                    }
                }
                AndroidView(
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            this.player = player
                            useController = true
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT,
                            )
                        }
                    },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
      }
      // A series carries its episodes here, under the player: a strip, the same
      // shape used elsewhere, and nothing at all for a film.
      if (episodeRefs.isNotEmpty()) {
        androidx.compose.foundation.lazy.LazyRow(
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
        ) {
            androidx.compose.foundation.lazy.itemsIndexed(episodeRefs) { index, ref ->
                androidx.compose.material3.FilterChip(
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
    }
}

private sealed interface PlayState {
    data object Loading : PlayState
    data object Failed : PlayState
    data class Ready(val candidates: List<StreamCandidate>) : PlayState
}
