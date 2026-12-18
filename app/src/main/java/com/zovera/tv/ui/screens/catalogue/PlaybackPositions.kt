/*
 * Copyright (C) 2025-2026 Flow | A-EDev
 *
 * This file is part of Flow (https://github.com/A-EDev/Flow).
 */

package com.zovera.tv.ui.screens.catalogue

import android.content.Context

/**
 * Where he stopped in each title, so coming back to a film carries on from
 * there instead of starting over. Kept on the device, keyed by the title page.
 */
object PlaybackPositions {

    private const val PREFS = "playback_positions"
    private const val MIN_RESUME_MS = 15_000L

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun of(context: Context, pageUrl: String): Long =
        if (pageUrl.isBlank()) 0L else prefs(context).getLong(pageUrl, 0L)

    /** Where to start again, or zero when starting over is the right thing. */
    fun resumeAt(context: Context, pageUrl: String, durationMs: Long): Long {
        val at = of(context, pageUrl)
        if (at < MIN_RESUME_MS) return 0L
        if (durationMs > 0 && at > durationMs - 15_000L) return 0L
        return at
    }

    fun save(context: Context, pageUrl: String, positionMs: Long, durationMs: Long) {
        if (pageUrl.isBlank()) return
        val editor = prefs(context).edit()
        if (positionMs < MIN_RESUME_MS) {
            editor.remove(pageUrl).apply()
            return
        }
        // Watched to the end: the next visit starts at the beginning.
        if (durationMs > 0 && positionMs > durationMs - 15_000L) {
            editor.remove(pageUrl).apply()
            return
        }
        editor.putLong(pageUrl, positionMs).apply()
    }
}
