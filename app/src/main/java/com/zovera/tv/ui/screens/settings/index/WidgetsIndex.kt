package com.zovera.tv.ui.screens.settings.index

import com.zovera.tv.R
import com.zovera.tv.ui.components.settings.SettingEntry
import com.zovera.tv.ui.components.settings.SettingsDestination
import com.zovera.tv.widget.core.FlowWidgetEntry
import com.zovera.tv.widget.core.FlowWidgets

internal object WidgetsIndex {
    fun entryFor(widget: FlowWidgetEntry) =
        SettingEntry(
            key = "widgets.${widget.id}",
            title = widget.label,
            summary = widget.description,
            section = R.string.settings_widgets_add_header,
            keywords = R.string.settings_keywords_widgets,
            destination = SettingsDestination.WIDGETS,
        )

    val all = FlowWidgets.catalog.map(::entryFor)
}
