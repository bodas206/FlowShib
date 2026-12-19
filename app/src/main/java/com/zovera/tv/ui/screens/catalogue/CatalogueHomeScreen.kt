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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.foundation.layout.size
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.zovera.tv.ui.components.layout.topbar.FlowTopBar
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.zovera.tv.data.providers.AppCtx
import com.zovera.tv.data.providers.CatalogueFeed
import com.zovera.tv.data.providers.HomeCache
import com.zovera.tv.data.providers.ChipSpec
import com.zovera.tv.data.providers.Work
import com.zovera.tv.data.providers.chipsFor
import com.zovera.tv.data.providers.filterBy

/**
 * Home: what our sources have, and nothing else.
 *
 * A card is a poster, a title and a year. There is no channel line and no view
 * count because this app has no channels and does not count views, and a made-up
 * number under a title would be a lie the user cannot check.
 */
@Composable
fun CatalogueHomeScreen(
    modifier: Modifier = Modifier,
    onOpen: (Work) -> Unit,
    onSearch: () -> Unit = {},
    onSettings: () -> Unit = {},
) {
    val state by produceState<CatalogueUi>(CatalogueUi.Loading) {
        // What was kept last time is on screen at once, so opening the app never
        // shows a spinner over a list the phone already has.
        val kept = withContext(Dispatchers.IO) {
            AppCtx.context?.let { context ->
                runCatching { HomeCache.read(context) }.getOrDefault(emptyList())
            }.orEmpty()
        }
        if (kept.isNotEmpty()) value = CatalogueUi.Ready(kept)

        val fresh = runCatching { CatalogueFeed.latest() }.getOrDefault(emptyList())
        value = when {
            fresh.isNotEmpty() -> CatalogueUi.Ready(fresh)
            // The sources gave nothing: his list stays, rather than the screen
            // emptying because a site had a bad day.
            kept.isNotEmpty() -> {
                android.util.Log.w("Zovera", "feed: nothing new, showing the ${kept.size} works kept")
                CatalogueUi.Ready(kept)
            }
            else -> CatalogueUi.Empty
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            // The bar the rest of the app has: his mark on the leading side, the
            // two actions that exist on the trailing one. It carries the status
            // bar inset, so the chips start under it rather than at the edge.
            FlowTopBar(
                title = {},
                leading = {
                    // The mark alone, painted as it is: the gradient is the mark,
                    // so it is never tinted to a theme colour.
                    androidx.compose.foundation.Image(
                        painter = painterResource(com.zovera.tv.R.drawable.z_mark),
                        contentDescription = null,
                        modifier = Modifier.padding(start = 4.dp).size(32.dp),
                    )
                },
                actions = {
                    // Settings comes from the bar's own global actions, so only
                    // search is added here: one icon each, never two gears.
                    IconButton(onClick = onSearch) {
                        Icon(
                            Icons.Outlined.Search,
                            contentDescription = stringResource(com.zovera.tv.R.string.search),
                        )
                    }

                },
            )
        },
    ) { padding ->
        when (val current = state) {
            CatalogueUi.Loading -> Box(Modifier.fillMaxSize().padding(padding), Alignment.Center) {
                CircularProgressIndicator()
            }
            CatalogueUi.Empty -> Box(Modifier.fillMaxSize().padding(padding), Alignment.Center) {
                Text(
                    "مفيش حاجة موجودة دلوقتي",
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            is CatalogueUi.Ready -> CatalogueBody(current.works, padding, onOpen)
        }
    }
}

private sealed interface CatalogueUi {
    data object Loading : CatalogueUi
    data object Empty : CatalogueUi
    data class Ready(val works: List<Work>) : CatalogueUi
}

@Composable
private fun CatalogueBody(
    works: List<Work>,
    padding: PaddingValues,
    onOpen: (Work) -> Unit,
) {
    val chips = remember(works) { chipsFor(works) }
    var selected by remember(works) { mutableStateOf(chips.first()) }
    val shown = remember(works, selected) { works.filterBy(selected) }

    Column(Modifier.fillMaxSize().padding(padding)) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            items(chips) { chip: ChipSpec ->
                FilterChip(
                    selected = chip == selected,
                    onClick = { selected = chip },
                    label = {
                        Text(
                            chip.label,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                        )
                    },
                )
            }
        }
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            contentPadding = PaddingValues(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            itemsIndexed(shown, key = { index, work -> "$index:${work.id}" }) { _, work ->
                CatalogueCard(work, onOpen)
            }
        }
    }
}

@Composable
private fun CatalogueCard(work: Work, onOpen: (Work) -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        AsyncImage(
            model = work.poster,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .clip(RoundedCornerShape(10.dp))
                .clickable { onOpen(work) },
        )
        Text(
            text = work.title,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 6.dp),
        )
        if (work.year.isNotBlank()) {
            Text(
                text = work.year,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
