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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.zovera.tv.data.providers.Catalog
import com.zovera.tv.data.providers.Titles
import com.zovera.tv.data.providers.Work
import kotlinx.coroutines.delay

/**
 * Search over our catalogue, and nothing else.
 *
 * It is deliberately exact: a result is kept only when every word the person
 * typed appears in its title, folded the way Arabic is folded so «اسود» finds
 * «أسود». A generous match that shows the wrong film is worse than showing
 * nothing, because the person cannot tell it is wrong until they have opened it.
 */
@Composable
fun CatalogueSearchScreen(
    modifier: Modifier = Modifier,
    onOpen: (Work) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var state by remember { mutableStateOf<SearchUi>(SearchUi.Idle) }
    val keyboard = LocalSoftwareKeyboardController.current

    LaunchedEffect(query) {
        val typed = query.trim()
        if (typed.length < 2) {
            state = SearchUi.Idle
            return@LaunchedEffect
        }
        // One search per pause, so typing does not fire a request per letter.
        delay(350)
        state = SearchUi.Searching
        val outcome = runCatching { Catalog.search(typed) }.getOrNull()
        val works = outcome?.works.orEmpty().filter { work -> matches(typed, work.title) }
        state = if (works.isEmpty()) SearchUi.Nothing else SearchUi.Found(works)
    }

    Scaffold(modifier = modifier.fillMaxSize()) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                placeholder = { Text(stringResource(com.zovera.tv.R.string.search)) },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            )
            when (val current = state) {
                SearchUi.Idle -> Unit
                SearchUi.Searching -> Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
                SearchUi.Nothing -> Box(Modifier.fillMaxSize(), Alignment.Center) {
                    Text(
                        // Arabic on every device: the catalogue speaks one
                        // language whatever the phone is set to.
                        "مش موجود",
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
                is SearchUi.Found -> LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    contentPadding = PaddingValues(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    // The index is part of the key so a source that hands back
                    // two rows for one title can never collide.
                    itemsIndexed(current.works, key = { index, work -> "$index:${work.id}" }) { _, work ->
                        SearchCard(work, onOpen)
                    }
                }
            }
        }
    }
}

private sealed interface SearchUi {
    data object Idle : SearchUi
    data object Searching : SearchUi
    data object Nothing : SearchUi
    data class Found(val works: List<Work>) : SearchUi
}

/** Every typed word must appear in the title, compared after Arabic folding. */
private fun matches(query: String, title: String): Boolean {
    val typed = Titles.words(query)
    if (typed.isEmpty()) return false
    val words = Titles.words(title).toSet()
    return typed.all { it in words }
}

@Composable
private fun SearchCard(work: Work, onOpen: (Work) -> Unit) {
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
