/*
 * Copyright (C) 2025-2026 Flow | A-EDev
 *
 * This file is part of Flow (https://github.com/A-EDev/Flow).
 */

package com.zovera.tv.data.providers

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext

/**
 * What the app shows when it opens: the newest of everything our sources have.
 *
 * The sources are asked at the same time, so one that is slow or down costs its
 * own row and nothing else. Rows for the same title from two sources become one
 * work, with the copies kept behind it, so the screen never shows the same film
 * twice because two sources both have it.
 */
object CatalogueFeed {

    private val providers: List<Provider> = listOf(AkwamProvider(), MySeedProvider(), YamProvider())

    /** Cached for the life of the process: a home screen does not re-crawl on every visit. */
    @Volatile private var cached: List<Work>? = null

    suspend fun latest(force: Boolean = false): List<Work> {
        cached?.let { if (!force) return it }
        val rows = withContext(Dispatchers.IO) {
            coroutineScope {
                providers.map { provider ->
                    async {
                        val rows = runCatching { provider.latest() }.getOrElse { error ->
                            android.util.Log.w("Zovera", "feed: ${provider.id} failed: ${error.message}")
                            emptyList()
                        }
                        // How many rows each source actually gave: a source that
                        // answers nothing is not a source, and the home screen
                        // must not pretend otherwise.
                        android.util.Log.w("Zovera", "feed: ${provider.id} rows=${rows.size}")
                        rows
                    }
                }.awaitAll().flatten()
            }
        }
        val works = merge(rows)
        if (works.isNotEmpty()) {
            cached = works
            // Kept on the phone as well: the next cold start shows these while
            // the sources are still being asked, and shows them for good if the
            // sources answer nothing at all.
            AppCtx.context?.let { context ->
                withContext(Dispatchers.IO) { HomeCache.write(context, works) }
            }
        }
        return works
    }

    /**
     * One work per title. The first row's name, year and poster win; the rest are
     * kept as [Work.rows] so the player can walk every source for it later.
     */
    fun merge(rows: List<TitleRow>): List<Work> =
        rows.groupBy { Titles.key(it.title).first }
            .map { (_, group) ->
                val first = group.first()
                Work(
                    id = first.url,
                    title = Titles.display(first.title),
                    year = first.year.ifBlank { group.firstNotNullOfOrNull { it.year }.orEmpty() },
                    kind = first.kind,
                    poster = first.poster.ifBlank { group.firstNotNullOfOrNull { it.poster }.orEmpty() },
                    pageUrl = first.url,
                    rows = group,
                )
            }
            .filter { it.title.isNotBlank() }
}
