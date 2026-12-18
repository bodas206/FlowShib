/*
 * Copyright (C) 2025-2026 Flow | A-EDev
 *
 * This file is part of Flow (https://github.com/A-EDev/Flow).
 */

package com.zovera.tv.ui.screens.catalogue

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.zovera.tv.ui.components.layout.topbar.FlowTopBar
import com.zovera.tv.data.providers.Catalog
import com.zovera.tv.data.providers.CatalogueFeed
import com.zovera.tv.data.providers.Work

/**
 * One title: what it is, how to play it, and what else is like it.
 *
 * No channel, no subscribe, no likes, no comments and no long description: this
 * catalogue has none of those, and an empty block pretending to be one is worse
 * than no block. The description is shown only when a source actually gives one.
 */
@Composable
fun CatalogueTitleScreen(
    pageUrl: String,
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
    onPlay: (Work) -> Unit,
) {
    val state by produceState<TitleUi>(TitleUi.Loading, pageUrl) {
        value = runCatching {
            val feed = CatalogueFeed.latest()
            val known = feed.firstOrNull { it.pageUrl == pageUrl || it.id == pageUrl }
            val work = known ?: Catalog.open(sourceOf(pageUrl), pageUrl)
            if (work == null) TitleUi.Missing else TitleUi.Ready(work, feed)
        }.getOrDefault(TitleUi.Missing)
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
            is TitleUi.Ready -> TitleBody(current.work, current.feed, padding, onPlay)
        }
    }
}

private sealed interface TitleUi {
    data object Loading : TitleUi
    data object Missing : TitleUi
    data class Ready(val work: Work, val feed: List<Work>) : TitleUi
}

/** Which source a page URL belongs to, read from its host. */
internal fun sourceOf(url: String): String =
    when {
        url.contains("myseed", ignoreCase = true) -> "myseed"
        url.contains("yam", ignoreCase = true) || url.contains("ahwak", ignoreCase = true) -> "yam"
        else -> "akwam"
    }

@Composable
private fun TitleBody(
    work: Work,
    feed: List<Work>,
    padding: PaddingValues,
    onPlay: (Work) -> Unit,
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
            Row(Modifier.fillMaxWidth().padding(12.dp)) {
                AsyncImage(
                    model = work.poster,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .width(120.dp)
                        .aspectRatio(2f / 3f)
                        .clip(RoundedCornerShape(10.dp)),
                )
                Column(Modifier.padding(start = 12.dp)) {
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
                        modifier = Modifier.padding(top = 6.dp),
                    )
                    Button(
                        onClick = { onPlay(work) },
                        modifier = Modifier.padding(top = 14.dp),
                    ) { Text("شاهد") }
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
                                    .clickable { onPlay(other) },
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

private fun kindLabel(kind: Work.Kind): String = when (kind) {
    Work.Kind.SERIES -> "مسلسل"
    Work.Kind.MOVIE -> "فيلم"
    Work.Kind.UNKNOWN -> ""
}
