package com.zovera.tv.data.contentfilter

import com.zovera.tv.data.local.PlayerPreferences
import com.zovera.tv.data.model.Video
import com.zovera.tv.di.ApplicationScope
import com.zovera.tv.innertube.pages.renderer.FeedItem
import com.zovera.tv.innertube.pages.renderer.FeedShelf
import com.zovera.tv.innertube.pages.renderer.videoOrNull
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The "Hide members-only videos" switch (#2575). Held as a value, like the AI channel list's matcher, because
 * the engine builds its exclusions synchronously; screens that page also watch [hides] to reload.
 */
@Singleton
class MembersOnlyFilter(
    enabled: Flow<Boolean>,
    scope: CoroutineScope,
) {
    @Inject
    constructor(
        preferences: PlayerPreferences,
        @ApplicationScope scope: CoroutineScope,
    ) : this(preferences.hideMembersOnly, scope)

    val hides: StateFlow<Boolean> = enabled.distinctUntilChanged().stateIn(scope, SharingStarted.Eagerly, false)

    fun current(): Boolean = hides.value
}

val Video.isMembersOnly: Boolean get() = membersOnlyText != null

fun FeedItem.isMembersOnly(): Boolean = videoOrNull()?.isMembersOnly == true

/** A shelf left with nothing is dropped rather than drawn as an empty header, as for Shorts. */
fun List<FeedShelf>.withoutMembersOnly(): List<FeedShelf> =
    mapNotNull { shelf ->
        val kept = shelf.items.filterNot(FeedItem::isMembersOnly)
        when {
            kept.size == shelf.items.size -> shelf
            kept.isEmpty() -> null
            else -> shelf.copy(items = kept)
        }
    }
