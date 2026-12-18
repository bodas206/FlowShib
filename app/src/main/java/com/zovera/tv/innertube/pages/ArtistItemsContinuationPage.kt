package com.zovera.tv.innertube.pages

import com.zovera.tv.innertube.models.YTItem

data class ArtistItemsContinuationPage(
    val items: List<YTItem>,
    val continuation: String?,
)
