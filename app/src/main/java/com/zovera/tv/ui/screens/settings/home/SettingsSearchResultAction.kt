package com.zovera.tv.ui.screens.settings.home

import com.zovera.tv.ui.components.settings.SettingEntry
import com.zovera.tv.ui.components.settings.SettingsDestination
import com.zovera.tv.ui.components.settings.SettingsTarget
import com.zovera.tv.ui.screens.settings.index.DestinationIndex
import com.zovera.tv.ui.screens.settings.index.HomeIndex

/**
 * What tapping a settings search result does. A result that opens a page keeps the query, so Back
 * returns to the same results; one handled on the settings list itself clears it, because the row
 * it highlights or the check it runs has to be on screen.
 */
internal sealed interface SettingsSearchResultAction {
    val keepsQuery: Boolean

    data object OpenDonations : SettingsSearchResultAction {
        override val keepsQuery = false
    }

    data object CheckForUpdates : SettingsSearchResultAction {
        override val keepsQuery = false
    }

    data class OpenPage(
        val page: SettingsDestination,
    ) : SettingsSearchResultAction {
        override val keepsQuery = true
    }

    data class Highlight(
        val key: String,
    ) : SettingsSearchResultAction {
        override val keepsQuery = false
    }

    data class OpenTarget(
        val target: SettingsTarget,
    ) : SettingsSearchResultAction {
        override val keepsQuery = true
    }

    companion object {
        fun of(entry: SettingEntry): SettingsSearchResultAction {
            val page = DestinationIndex.destinationOf(entry)
            return when {
                entry.key == HomeIndex.support.key -> OpenDonations
                entry.key == HomeIndex.checkForUpdates.key -> CheckForUpdates
                page != null -> OpenPage(page)
                entry.destination == SettingsDestination.HOME -> Highlight(entry.key)
                else -> OpenTarget(entry.target)
            }
        }
    }
}
