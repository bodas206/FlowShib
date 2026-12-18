/*
 * Copyright (C) 2025-2026 Flow | A-EDev
 *
 * This file is part of Flow (https://github.com/A-EDev/Flow).
 */

package com.zovera.tv.ui.screens.catalogue

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import com.zovera.tv.data.providers.StreamCandidate

/**
 * The one player in the app.
 *
 * It outlives the screen that started it, which is what makes the mini player
 * possible: leaving the player screen does not stop the film, it shrinks it.
 * Only closing it, or opening another title, releases the media.
 */
@UnstableApi
object PlaybackHost {

    private var player: ExoPlayer? = null

    /** What is playing, for the mini player and for the screen to restore into. */
    var current by mutableStateOf<NowPlaying?>(null)
        private set

    /** True while the full screen player is the surface; false when minimised. */
    var expanded by mutableStateOf(false)

    data class NowPlaying(
        val title: String,
        val pageUrl: String,
        val candidate: StreamCandidate,
        val positionMs: Long = 0L,
    )

    fun engine(context: Context): ExoPlayer =
        player ?: ExoPlayer.Builder(context.applicationContext).build().also { player = it }

    fun play(context: Context, now: NowPlaying) {
        val engine = engine(context)
        val headers = buildMap {
            if (now.candidate.referer.isNotBlank()) put("Referer", now.candidate.referer)
            if (now.candidate.origin.isNotBlank()) put("Origin", now.candidate.origin)
        }
        val factory = DefaultHttpDataSource.Factory()
            .setDefaultRequestProperties(headers)
            .setUserAgent("Mozilla/5.0")
        val source = ProgressiveMediaSource.Factory(factory)
            .createMediaSource(MediaItem.fromUri(now.candidate.url))
        engine.setMediaSource(source)
        engine.prepare()
        engine.playWhenReady = true
        current = now
        expanded = true
    }

    /** Shrinks to the mini player without stopping the sound. */
    fun minimise() {
        expanded = false
    }

    fun expand() {
        expanded = true
    }

    fun close() {
        player?.stop()
        player?.clearMediaItems()
        current = null
        expanded = false
    }

    fun release() {
        player?.release()
        player = null
        current = null
        expanded = false
    }

    fun isPlaying(): Boolean = player?.isPlaying == true
}
