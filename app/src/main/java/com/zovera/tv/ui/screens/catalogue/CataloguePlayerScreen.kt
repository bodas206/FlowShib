/*
 * Copyright (C) 2025-2026 Flow | A-EDev
 *
 * This file is part of Flow (https://github.com/A-EDev/Flow).
 */

package com.zovera.tv.ui.screens.catalogue

import android.app.Activity
import android.content.pm.ActivityInfo
import android.util.Log
import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.FullscreenExit
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.zovera.tv.data.providers.Catalog
import com.zovera.tv.data.providers.CatalogueFeed
import com.zovera.tv.data.providers.EpisodeRef
import com.zovera.tv.data.providers.Unwrap
import com.zovera.tv.data.providers.Work
import kotlinx.coroutines.delay

/**
 * The player: the film fills the screen, its episodes sit under it, and leaving
 * the screen does not stop it.
 *
 * Fullscreen is a real toggle: the system bars go, the screen turns to landscape
 * and comes back the way it was. Back does not kill the film either, it shrinks
 * it to the mini player, which is the behaviour he asked for. The controls come
 * out on a tap and put themselves away again, and the touches on the film are
 * the ones YouTube taught him: a double tap on a side jumps ten seconds, a
 * sideways drag scrubs, and a vertical drag on either half moves the brightness
 * or the sound.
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
    var controlsVisible by remember { mutableStateOf(true) }
    var hud by remember { mutableStateOf<String?>(null) }

    val resolved by produceState<PlayState>(PlayState.Loading, pageUrl, episodeKey) {
        value = runCatching {
            val feed = CatalogueFeed.latest()
            feed.firstOrNull { it.pageUrl == pageUrl || it.id == pageUrl }
                ?: Catalog.open(sourceOf(pageUrl), pageUrl)
        }.onFailure { Log.w(TAG, "play: no work for $pageUrl", it) }
            .getOrNull()?.let { work ->
            if (work.kind == Work.Kind.SERIES && episodeRefs.isEmpty()) {
                episodeRefs = runCatching { Catalog.episodes(work) }.getOrDefault(emptyList())
            }
            val chosen = episodeRefs.getOrNull(episodeKey)
            val streams = runCatching {
                if (chosen == null) Catalog.streams(work)
                else Catalog.streamsFor(work, listOf(chosen))
            }.onFailure { Log.w(TAG, "play: ${work.title} streams threw", it) }
                .getOrElse { Catalog.Streams() }
            Log.w(
                TAG,
                "play: ${work.title} rows=" + work.rows.map { it.source + " " + it.url } +
                    " candidates=" + streams.candidates.map { it.quality + " " + it.url } +
                    " errors=" + streams.errors,
            )
            val playable = streams.candidates.filter { it.unwrap is Unwrap.None }
            if (playable.isEmpty()) PlayState.Failed
            else {
                val key = if (work.kind == Work.Kind.SERIES) "$pageUrl#$episodeKey" else pageUrl
                PlayState.Ready(work.title, pageUrl, playable, key)
            }
        } ?: PlayState.Failed
    }

    // Hand the chosen stream to the one player in the app.
    DisposableEffect(resolved) {
        val ready = resolved as? PlayState.Ready
        if (ready != null) {
            PlaybackHost.play(
                context,
                PlaybackHost.NowPlaying(ready.title, ready.pageUrl, ready.candidates.first(), ready.positionKey),
            )
        }
        onDispose { }
    }

    // Leaving the screen keeps the film going, but writes down where it stands.
    DisposableEffect(Unit) {
        onDispose { PlaybackHost.rememberPosition() }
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
        Log.w(TAG, "player: back, fullscreen=$fullscreen")
        if (fullscreen) fullscreen = false else onMinimise()
    }

    // The controls put themselves away, the way they do on YouTube.
    LaunchedEffect(controlsVisible, hud) {
        if (controlsVisible && hud == null) {
            delay(3500)
            controlsVisible = false
        }
    }

    LaunchedEffect(hud) {
        if (hud != null) {
            delay(1100)
            hud = null
        }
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
                        onFullscreen = {
                            fullscreen = !fullscreen
                            Log.w(TAG, "player: fullscreen=$fullscreen")
                        },
                    )
                }
                if (!fullscreen && episodeRefs.isNotEmpty()) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = if (controlsVisible) 72.dp else 0.dp)
                            .background(Color.Black.copy(alpha = 0.7f)),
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
            }
        }
    }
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
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Black.copy(alpha = 0.6f), Color.Transparent),
                    ),
                )
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Spacer(Modifier.weight(1f))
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
        }
    }
}

private const val TAG = "Zovera"

private val SPEEDS = listOf(1f, 1.25f, 1.5f, 2f, 0.75f)

private fun nextSpeed(current: Float): Float =
    SPEEDS.getOrElse(SPEEDS.indexOfFirst { kotlin.math.abs(it - current) < 0.01f } + 1) { SPEEDS.first() }

private fun trimSpeed(value: Float): String =
    if (value == value.toInt().toFloat()) value.toInt().toString() else value.toString()

private sealed interface PlayState {
    data object Loading : PlayState
    data object Failed : PlayState
    data class Ready(
        val title: String,
        val pageUrl: String,
        val candidates: List<com.zovera.tv.data.providers.StreamCandidate>,
        val positionKey: String,
    ) : PlayState
}
