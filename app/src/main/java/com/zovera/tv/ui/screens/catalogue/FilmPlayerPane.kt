/*
 * Copyright (C) 2025-2026 Flow | A-EDev
 *
 * This file is part of Flow (https://github.com/A-EDev/Flow).
 */

package com.zovera.tv.ui.screens.catalogue

import android.view.ViewGroup
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.FullscreenExit
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.style.TextDirection
import androidx.media3.exoplayer.ExoPlayer
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.PlayerView
import com.zovera.tv.data.providers.Catalog
import com.zovera.tv.data.providers.EpisodeRef
import com.zovera.tv.data.providers.Unwrap
import com.zovera.tv.data.providers.Work
import kotlinx.coroutines.delay

/**
 * The film itself: a surface that starts playing as soon as the page it sits on
 * opens, with the touches, the controls and the words that say what a touch did.
 *
 * It is only a view onto [PlaybackHost], the one player in the app, so the same
 * film carries on when this pane leaves the screen and shrinks into the mini
 * player, and comes back where it was.
 */
@OptIn(UnstableApi::class)
@Composable
fun FilmPlayerPane(
    work: Work,
    episode: EpisodeRef?,
    fullscreen: Boolean,
    onToggleFullscreen: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var controlsVisible by remember { mutableStateOf(true) }
    var hud by remember { mutableStateOf<String?>(null) }

    val resolved by produceState<FilmState>(FilmState.Loading, work.id, episode?.url) {
        value = runCatching {
            val streams = if (episode == null) Catalog.streams(work) else Catalog.streamsFor(work, listOf(episode))
            val playable = streams.candidates.filter { it.unwrap is Unwrap.None }
            if (playable.isEmpty()) FilmState.Failed else FilmState.Ready(playable)
        }.getOrDefault(FilmState.Failed)
    }

    DisposableEffect(resolved, work.id, episode?.url) {
        val ready = resolved as? FilmState.Ready
        if (ready != null) {
            val key = if (episode == null) work.pageUrl else "${work.pageUrl}#${episode.url}"
            PlaybackHost.play(
                context,
                PlaybackHost.NowPlaying(work.title, work.pageUrl, ready.candidates.first(), key),
            )
        }
        onDispose { }
    }

    // The controls put themselves away while the film runs.
    LaunchedEffect(controlsVisible, hud) {
        if (controlsVisible && hud == null) {
            delay(3500)
            controlsVisible = false
        }
    }

    LaunchedEffect(hud) {
        if (hud != null) {
            // Long enough for the harness to photograph the word it puts up.
            delay(2200)
            hud = null
        }
    }

    Box(modifier.background(Color.Black)) {
        when (val state = resolved) {
            FilmState.Loading ->
                CircularProgressIndicator(color = Color.White, modifier = Modifier.align(Alignment.Center).size(36.dp))
            FilmState.Failed ->
                Text(
                    "مش شغال",
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.align(Alignment.Center).padding(16.dp),
                )
            is FilmState.Ready -> {
                val engine = remember { PlaybackHost.engine(context) }
                AndroidView(
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            player = engine
                            useController = false
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT,
                            )
                        }
                    },
                    modifier = Modifier.fillMaxSize(),
                )
                PlayerGestureLayer(
                    engine = engine,
                    onTap = { controlsVisible = !controlsVisible },
                    onHud = { hud = it },
                    modifier = Modifier.fillMaxSize(),
                )
                hud?.let { word ->
                    Text(
                        word,
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.6f))
                            .padding(horizontal = 18.dp, vertical = 10.dp),
                    )
                }
                if (controlsVisible) {
                    PlayerControls(
                        engine = engine,
                        fullscreen = fullscreen,
                        speed = PlaybackHost.speed,
                        onSpeed = {
                            val next = nextSpeed(PlaybackHost.speed)
                            PlaybackHost.chooseSpeed(next)
                            hud = "${trimSpeed(next)}×"
                        },
                        onFullscreen = { onToggleFullscreen(!fullscreen) },
                    )
                }
            }
        }
    }
}

private sealed interface FilmState {
    data object Loading : FilmState
    data object Failed : FilmState
    data class Ready(val candidates: List<com.zovera.tv.data.providers.StreamCandidate>) : FilmState
}

/**
 * Play, pause, where the film stands, its speed and fullscreen. Nothing here
 * stays on screen while the film runs.
 */
@OptIn(UnstableApi::class)
@Composable
private fun PlayerControls(
    engine: ExoPlayer,
    fullscreen: Boolean,
    speed: Float,
    onSpeed: () -> Unit,
    onFullscreen: () -> Unit,
) {
    var position by remember { mutableLongStateOf(0L) }
    var duration by remember { mutableLongStateOf(0L) }
    var playing by remember { mutableStateOf(false) }
    var scrubbing by remember { mutableStateOf(false) }
    var scrubTo by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(engine) {
        while (true) {
            if (!scrubbing) position = engine.currentPosition.coerceAtLeast(0L)
            duration = engine.duration.coerceAtLeast(0L)
            playing = engine.isPlaying
            delay(400)
        }
    }

    val span = if (duration > 0L) duration.toFloat() else 1f
    val shown = if (scrubbing) scrubTo else position.toFloat()

    Box(Modifier.fillMaxSize()) {
        IconButton(
            onClick = { PlaybackHost.togglePlay() },
            modifier = Modifier
                .align(Alignment.Center)
                .size(64.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.4f)),
        ) {
            Icon(
                if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(38.dp),
            )
        }

        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.6f)),
                    ),
                )
                .padding(horizontal = 10.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                clock(shown.toLong()),
                color = Color.White,
                style = MaterialTheme.typography.labelMedium.copy(textDirection = TextDirection.Ltr),
            )
            Slider(
                value = shown.coerceIn(0f, span),
                onValueChange = {
                    scrubbing = true
                    scrubTo = it
                },
                onValueChangeFinished = {
                    engine.seekTo(scrubTo.toLong())
                    scrubbing = false
                },
                valueRange = 0f..span,
                modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
            )
            Text(
                clock(duration),
                color = Color.White,
                style = MaterialTheme.typography.labelMedium.copy(textDirection = TextDirection.Ltr),
            )
            TextButton(onClick = onSpeed) {
                Text(
                    "${trimSpeed(speed)}×",
                    color = Color.White,
                    style = MaterialTheme.typography.labelLarge.copy(textDirection = TextDirection.Ltr),
                )
            }
            IconButton(onClick = onFullscreen) {
                Icon(
                    if (fullscreen) Icons.Outlined.FullscreenExit else Icons.Outlined.Fullscreen,
                    contentDescription = null,
                    tint = Color.White,
                )
            }
        }
    }
}

private const val TAG = "Zovera"

private val SPEEDS = listOf(1f, 1.25f, 1.5f, 2f, 0.75f)

internal fun nextSpeed(current: Float): Float =
    SPEEDS.getOrElse(SPEEDS.indexOfFirst { kotlin.math.abs(it - current) < 0.01f } + 1) { SPEEDS.first() }

internal fun trimSpeed(value: Float): String =
    if (value == value.toInt().toFloat()) value.toInt().toString() else value.toString()
