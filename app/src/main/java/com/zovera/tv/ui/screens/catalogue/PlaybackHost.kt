/*
 * Copyright (C) 2025-2026 Flow | A-EDev
 *
 * This file is part of Flow (https://github.com/A-EDev/Flow).
 */

package com.zovera.tv.ui.screens.catalogue

import android.content.Context
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackParameters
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
    private var listener: Player.Listener? = null

    /** What is playing, for the mini player and for the screen to restore into. */
    var current by mutableStateOf<NowPlaying?>(null)
        private set

    /** True while the full screen player is the surface; false when minimised. */
    var expanded by mutableStateOf(false)

    /**
     * True while the film is in fullscreen, so the app's own bar gets out of the
     * way too. Hiding the system bars alone would leave the tab bar sitting on
     * the picture.
     */
    var immersive by mutableStateOf(false)

    /** The speed he picked, kept across films until he changes it again. */
    var speed by mutableFloatStateOf(1f)
        private set

    data class NowPlaying(
        val title: String,
        val pageUrl: String,
        val candidate: StreamCandidate,
        val positionKey: String = pageUrl,
    )

    fun engine(context: Context): ExoPlayer =
        player ?: ExoPlayer.Builder(context.applicationContext).build().also { engine ->
            appContext = context.applicationContext
            engine.playbackParameters = PlaybackParameters(speed)
            player = engine
            listener = object : Player.Listener {
                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    if (!isPlaying) rememberPosition()
                }

                override fun onPlaybackStateChanged(playbackState: Int) {
                    if (playbackState == Player.STATE_ENDED) rememberPosition()
                }
            }.also { engine.addListener(it) }
        }

    fun play(context: Context, now: NowPlaying) {
        val engine = engine(context)
        val playing = current
        // The same film again is not a restart: it comes back where it was.
        // Only the title and the episode decide this. The stream address is
        // signed and changes on every resolve, so comparing it would restart
        // the film every time he came back to the page.
        if (playing != null && playing.positionKey == now.positionKey) {
            expanded = true
            // The surface was handed to the mini player and back; a seek to
            // where it already is makes the picture draw again immediately
            // instead of waiting for the next frame.
            engine.seekTo(engine.currentPosition)
            Log.w("Zovera", "play: same film, carrying on at ${engine.currentPosition}")
            return
        }
        rememberPosition()
        val headers = buildMap {
            if (now.candidate.referer.isNotBlank()) put("Referer", now.candidate.referer)
            if (now.candidate.origin.isNotBlank()) put("Origin", now.candidate.origin)
        }
        val factory = DefaultHttpDataSource.Factory()
            .setDefaultRequestProperties(headers)
            .setUserAgent("Mozilla/5.0")
        val source = ProgressiveMediaSource.Factory(factory)
            .createMediaSource(MediaItem.fromUri(now.candidate.url))
        val resumeAt = PlaybackPositions.resumeAt(context, now.positionKey, 0L)
        Log.w("Zovera", "play: ${now.title} from $resumeAt")
        engine.setMediaSource(source)
        if (resumeAt > 0L) engine.seekTo(resumeAt)
        engine.prepare()
        engine.playWhenReady = true
        engine.playbackParameters = PlaybackParameters(speed)
        current = now
        expanded = true
    }

    /**
     * Bumped when the mini player is tapped: the shell listens and opens the
     * title page of whatever is playing, which is where the film is drawn.
     */
    var openRequest by mutableIntStateOf(0)
        private set

    fun requestOpen() {
        expanded = true
        openRequest += 1
    }

    /** Shrinks to the mini player without stopping the sound. */
    fun minimise() {
        expanded = false
    }

    fun expand() {
        expanded = true
    }

    fun togglePlay() {
        val engine = player ?: return
        if (engine.isPlaying) engine.pause() else engine.play()
    }

    fun chooseSpeed(value: Float) {
        speed = value
        player?.playbackParameters = PlaybackParameters(value)
    }

    fun close() {
        rememberPosition()
        player?.stop()
        player?.clearMediaItems()
        current = null
        expanded = false
    }

    fun release() {
        rememberPosition()
        player?.release()
        player = null
        listener = null
        current = null
        expanded = false
    }

    fun isPlaying(): Boolean = player?.isPlaying == true

    /** Writes where the film stands, so the title page can carry on from it. */
    fun rememberPosition() {
        val now = current ?: return
        val engine = player ?: return
        val context = appContext ?: return
        PlaybackPositions.save(context, now.positionKey, engine.currentPosition, engine.duration)
    }

    private var appContext: Context? = null
}
