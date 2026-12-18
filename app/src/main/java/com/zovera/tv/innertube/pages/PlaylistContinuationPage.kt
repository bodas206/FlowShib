package com.zovera.tv.innertube.pages

import com.zovera.tv.innertube.models.SongItem

data class PlaylistContinuationPage(
    val songs: List<SongItem>,
    val continuation: String?,
)
