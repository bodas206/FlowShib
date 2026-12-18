/*
 * Copyright (C) 2025-2026 Flow | A-EDev
 *
 * This file is part of Flow (https://github.com/A-EDev/Flow).
 */

package io.github.aedev.flow.data.providers

import io.github.aedev.flow.data.model.Video

/**
 * Our catalogue, shaped as the cards this app already knows how to draw.
 *
 * Flow's rows, cards and player all speak [Video]. Rather than rewrite the
 * interface, a work becomes one of those, so the screen shows a film or a series
 * from our sources and nothing above this file knows where it came from.
 *
 * Three fields have no honest equivalent and are deliberately left empty: a
 * channel, a view count and a like count. There are no channels in this app and
 * inventing a number of views would be a lie printed under the title.
 */
fun Work.toCatalogueVideo(): Video =
    Video(
        id = id,
        title = title,
        channelName = "",
        channelId = "",
        thumbnailUrl = poster,
        // A film's length is only known once its stream is read; the card shows
        // the year instead of a made-up duration.
        duration = 0,
        viewCount = 0,
        uploadDate = year,
        description = "",
        isMusic = false,
        isLive = false,
        isShort = false,
    )

/** The whole catalogue as cards, in the order the catalogue gives them. */
fun List<Work>.toCatalogueVideos(): List<Video> = map { it.toCatalogueVideo() }

/** What a chip filters on. Each chip answers one question and only that one. */
enum class CatalogueChip { ALL, YEAR, ARABIC, FOREIGN, SERIES, FILMS }

data class ChipSpec(val chip: CatalogueChip, val label: String, val year: String = "")

/** Arabic script in the title is the only signal a source gives about origin. */
fun Work.isArabicTitle(): Boolean = title.any { it in '\u0600'..'\u06FF' }

/**
 * The chips this catalogue can honestly offer: All, then one per year that
 * actually appears in it, newest first, then Arabic and Foreign when both exist,
 * then Series and Films when both exist. Nothing is listed that would open an
 * empty screen, and nothing is listed that would show something from another
 * chip: a 2025 title is in 2025 and nowhere else on the year dimension, an Arabic
 * title is in Arabic and never in Foreign.
 */
fun chipsFor(works: List<Work>): List<ChipSpec> {
    val chips = mutableListOf(ChipSpec(CatalogueChip.ALL, "All"))
    works.mapNotNull { it.year.take(4).takeIf { y -> y.length == 4 && y.all(Char::isDigit) } }
        .distinct()
        .sortedDescending()
        .forEach { year -> chips += ChipSpec(CatalogueChip.YEAR, year, year) }
    val arabic = works.count { it.isArabicTitle() }
    val foreign = works.size - arabic
    if (arabic > 0) chips += ChipSpec(CatalogueChip.ARABIC, "Arabic")
    if (foreign > 0) chips += ChipSpec(CatalogueChip.FOREIGN, "Foreign")
    if (works.any { it.kind == Work.Kind.SERIES }) chips += ChipSpec(CatalogueChip.SERIES, "Series")
    if (works.any { it.kind == Work.Kind.MOVIE }) chips += ChipSpec(CatalogueChip.FILMS, "Films")
    return chips
}

/** Applies one chip. [ALL] is everything, which is what home opens on. */
fun List<Work>.filterBy(chip: ChipSpec): List<Work> =
    when (chip.chip) {
        CatalogueChip.ALL -> this
        CatalogueChip.YEAR -> filter { it.year.take(4) == chip.year }
        CatalogueChip.ARABIC -> filter { it.isArabicTitle() }
        CatalogueChip.FOREIGN -> filter { !it.isArabicTitle() }
        CatalogueChip.SERIES -> filter { it.kind == Work.Kind.SERIES }
        CatalogueChip.FILMS -> filter { it.kind == Work.Kind.MOVIE }
    }
