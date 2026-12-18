package com.zovera.tv.innertube.pages

import com.zovera.tv.innertube.models.Album
import com.zovera.tv.innertube.models.Artist
import com.zovera.tv.innertube.models.BrowseEndpoint
import com.zovera.tv.innertube.models.PlaylistPanelVideoRenderer
import com.zovera.tv.innertube.models.SongItem
import com.zovera.tv.innertube.models.WatchEndpoint
import com.zovera.tv.innertube.models.oddElements
import com.zovera.tv.innertube.models.splitBySeparator
import com.zovera.tv.innertube.utils.parseTime

data class NextResult(
    val title: String? = null,
    val items: List<SongItem>,
    val currentIndex: Int? = null,
    val lyricsEndpoint: BrowseEndpoint? = null,
    val relatedEndpoint: BrowseEndpoint? = null,
    val continuation: String?,
    val endpoint: WatchEndpoint, // current or continuation next endpoint
)

object NextPage {
    fun fromPlaylistPanelVideoRenderer(renderer: PlaylistPanelVideoRenderer): SongItem? {
        val longByLineRuns = renderer.longBylineText?.runs?.splitBySeparator() ?: return null
        val counts =
            longByLineRuns
                .drop(1)
                .filter { segment -> segment.firstOrNull()?.navigationEndpoint == null }
                .mapNotNull { segment -> segment.firstOrNull()?.text }
                .filter { text -> text.any { !it.isDigit() } }
        return SongItem(
            id = renderer.videoId ?: return null,
            title =
                renderer.title
                    ?.runs
                    ?.firstOrNull()
                    ?.text ?: return null,
            artists =
                longByLineRuns.firstOrNull()?.oddElements()?.map {
                    Artist(
                        name = it.text,
                        id = it.navigationEndpoint?.browseEndpoint?.browseId,
                    )
                } ?: return null,
            album =
                longByLineRuns
                    .getOrNull(1)
                    ?.firstOrNull()
                    ?.takeIf {
                        it.navigationEndpoint?.browseEndpoint != null
                    }?.let {
                        Album(
                            name = it.text,
                            id = it.navigationEndpoint?.browseEndpoint?.browseId!!,
                        )
                    },
            duration =
                renderer.lengthText
                    ?.runs
                    ?.firstOrNull()
                    ?.text
                    ?.parseTime() ?: return null,
            musicVideoType = renderer.navigationEndpoint.musicVideoType,
            thumbnail =
                renderer.thumbnail.thumbnails
                    .lastOrNull()
                    ?.url ?: return null,
            explicit =
                renderer.badges?.find {
                    it.musicInlineBadgeRenderer?.icon?.iconType == "MUSIC_EXPLICIT_BADGE"
                } != null,
            viewCountText = counts.getOrNull(0),
            likeCountText = counts.getOrNull(1),
        )
    }
}
