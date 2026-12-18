package com.zovera.tv.ui.components.videoplayer.subtitle

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zovera.tv.data.local.AppFontPreferences
import com.zovera.tv.data.local.ImportedFont

/** The font imported in Appearance › Font, read off the main thread; null while loading or when there is none. */
@Composable
internal fun rememberImportedFont(): ImportedFont? {
    val context = LocalContext.current
    val preferences = remember(context) { AppFontPreferences(context.applicationContext) }
    val font by preferences.importedFont.collectAsStateWithLifecycle(initialValue = null)
    return font
}
