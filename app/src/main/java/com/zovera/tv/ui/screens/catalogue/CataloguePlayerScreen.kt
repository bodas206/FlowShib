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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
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
    val resolved by produceState<PlayState>(PlayState.Loading, pageUrl) {
        value = runCatching {
            val feed = CatalogueFeed.latest()
            feed.firstOrNull { it.pageUrl == pageUrl || it.id == pageUrl }
                ?: Catalog.open(sourceOf(pageUrl), pageUrl)
        }.getOrNull()?.let { work ->
            val candidates = runCatching { Catalog.streams(work).candidates }.getOrDefault(emptyList())
            val playable = candidates.firstOrNull { it.unwrap is Unwrap.None }
            if (playable == null) PlayState.Failed else PlayState.Ready(playable)
        } ?: PlayState.Failed
    }

    val player = remember {
        ExoPlayer.Builder(context).build()
    }
    DisposableEffect(Unit) {
        onDispose { player.release() }
    }

    Box(modifier.fillMaxSize().background(Color.Black), Alignment.Center) {
        when (val current = resolved) {
            PlayState.Loading -> CircularProgressIndicator(color = Color.White)
            PlayState.Failed -> Text(
                "مش شغال",
                color = Color.White,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(16.dp),
            )
            is PlayState.Ready -> {
                val candidate = current.candidate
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
                    player.setMediaSource(mediaSource)
                    player.prepare()
                    player.playWhenReady = true
                    onDispose { player.stop() }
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
}

private sealed interface PlayState {
    data object Loading : PlayState
    data object Failed : PlayState
    data class Ready(val candidate: StreamCandidate) : PlayState
}
