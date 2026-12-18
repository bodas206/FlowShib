/*
 * Copyright (C) 2025-2026 Flow | A-EDev
 *
 * This file is part of Flow (https://github.com/A-EDev/Flow).
 */

package com.zovera.tv.ui.screens.catalogue

import android.app.Activity
import android.content.pm.ActivityInfo
import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import coil3.compose.AsyncImage
import com.zovera.tv.ui.components.layout.topbar.FlowTopBar
import com.zovera.tv.data.providers.Catalog
import com.zovera.tv.data.providers.CatalogueFeed
import com.zovera.tv.data.providers.EpisodeRef
import com.zovera.tv.data.providers.Work

/**
 * One title, with the film already playing at the top of it.
 *
 * He asked for this shape: open a title and it plays, and everything else sits
 * under it - the name and the year, the episodes for a series, then what else
 * looks like it. There is no separate player screen and no button to press
 * first. Leaving the page does not stop the film, it shrinks into the mini
 * player, and coming back to the title carries on where it was.
 */
@Composable
fun CatalogueTitleScreen(
    pageUrl: String,
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
    onOpen: (Work) -> Unit = {},
) {
    val context = LocalContext.current
    val activity = context as? Activity
    var fullscreen by remember { mutableStateOf(false) }
    var episodes by remember(pageUrl) { mutableStateOf<List<EpisodeRef>>(emptyList()) }
    var episodeKey by remember(pageUrl) { mutableIntStateOf(0) }

    val state by produceState<TitleUi>(TitleUi.Loading, pageUrl) {
        value = runCatching {
            val feed = CatalogueFeed.latest()
            val known = feed.firstOrNull { it.pageUrl == pageUrl || it.id == pageUrl }
            val work = known ?: Catalog.open(sourceOf(pageUrl), pageUrl)
            if (work == null) {
                TitleUi.Missing
            } else {
                if (work.kind == Work.Kind.SERIES) {
                    episodes = runCatching { Catalog.episodes(work) }.getOrDefault(emptyList())
                }
                TitleUi.Ready(work, feed)
            }
        }.onFailure { Log.w(TAG, "title: $pageUrl", it) }
            .getOrDefault(TitleUi.Missing)
    }

    // Fullscreen: bars away, landscape, the app's own chrome away too, and all
    // of it undone on the way out.
    DisposableEffect(fullscreen) {
        val window = activity?.window
        if (window != null) {
            val controller = WindowCompat.getInsetsController(window, window.decorView)
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            PlaybackHost.immersive = fullscreen
            if (fullscreen) {
                controller.hide(WindowInsetsCompat.Type.systemBars())
                activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            } else {
                controller.show(WindowInsetsCompat.Type.systemBars())
                activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
        }
        onDispose {
            PlaybackHost.immersive = false
            if (window != null) {
                WindowCompat.getInsetsController(window, window.decorView)
                    .show(WindowInsetsCompat.Type.systemBars())
                activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
        }
    }

    // Leaving the page keeps the film going and writes down where it stands.
    DisposableEffect(Unit) {
        onDispose { PlaybackHost.rememberPosition() }
    }

    BackHandler {
        Log.w(TAG, "title: back, fullscreen=$fullscreen")
        if (fullscreen) {
            fullscreen = false
        } else {
            PlaybackHost.minimise()
            onBack()
        }
    }

    val ready = state as? TitleUi.Ready
    if (fullscreen && ready != null) {
        FilmPlayerPane(
            work = ready.work,
            episode = episodes.getOrNull(episodeKey),
            fullscreen = true,
            onToggleFullscreen = { fullscreen = it },
            modifier = Modifier.fillMaxSize(),
        )
        return
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = { FlowTopBar(title = {}, onBack = onBack) },
    ) { padding ->
        when (val current = state) {
            TitleUi.Loading -> Box(Modifier.fillMaxSize().padding(padding), Alignment.Center) {
                CircularProgressIndicator()
            }
            TitleUi.Missing -> Box(Modifier.fillMaxSize().padding(padding), Alignment.Center) {
                Text("مش موجود", style = MaterialTheme.typography.titleMedium)
            }
            is TitleUi.Ready -> TitleBody(
                work = current.work,
                feed = current.feed,
                episodes = episodes,
                episodeKey = episodeKey,
                onEpisode = { episodeKey = it },
                fullscreen = fullscreen,
                onToggleFullscreen = { fullscreen = it },
                padding = padding,
                onOpen = onOpen,
            )
        }
    }
}

@Composable
private fun TitleBody(
    work: Work,
    feed: List<Work>,
    episodes: List<EpisodeRef>,
    episodeKey: Int,
    onEpisode: (Int) -> Unit,
    fullscreen: Boolean,
    onToggleFullscreen: (Boolean) -> Unit,
    padding: PaddingValues,
    onOpen: (Work) -> Unit,
) {
    val similar = remember(work, feed) {
        feed.filter { it.id != work.id }
            .sortedByDescending { it.kind == work.kind && it.year == work.year }
            .take(12)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(padding),
        contentPadding = PaddingValues(bottom = 24.dp),
    ) {
        item {
            FilmPlayerPane(
                work = work,
                episode = episodes.getOrNull(episodeKey),
                fullscreen = fullscreen,
                onToggleFullscreen = onToggleFullscreen,
                modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f),
            )
        }
        item {
            Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp)) {
                Text(
                    work.title,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    listOf(work.year, kindLabel(work.kind)).filter { it.isNotBlank() }.joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
        if (episodes.isNotEmpty()) {
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    itemsIndexed(episodes) { index, ref ->
                        FilterChip(
                            selected = index == episodeKey,
                            onClick = { onEpisode(index) },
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
        if (similar.isNotEmpty()) {
            item {
                Text(
                    "زي ده",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(start = 12.dp, top = 12.dp, bottom = 8.dp),
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(similar, key = { it.id }) { other ->
                        Column(Modifier.width(104.dp)) {
                            AsyncImage(
                                model = other.poster,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(2f / 3f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onOpen(other) },
                            )
                            Text(
                                other.title,
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(top = 4.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Which source a page URL belongs to, read from its host. */
internal fun sourceOf(url: String): String =
    when {
        url.contains("myseed", ignoreCase = true) -> "myseed"
        url.contains("yam", ignoreCase = true) || url.contains("ahwak", ignoreCase = true) -> "yam"
        else -> "akwam"
    }

private const val TAG = "Zovera"

private sealed interface TitleUi {
    data object Loading : TitleUi
    data object Missing : TitleUi
    data class Ready(val work: Work, val feed: List<Work>) : TitleUi
}

private fun kindLabel(kind: Work.Kind): String = when (kind) {
    Work.Kind.SERIES -> "مسلسل"
    Work.Kind.MOVIE -> "فيلم"
    Work.Kind.UNKNOWN -> ""
}
