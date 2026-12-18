/*
 * Copyright (C) 2025-2026 Flow | A-EDev
 *
 * This file is part of Flow (https://github.com/A-EDev/Flow).
 */

package com.zovera.tv.ui.screens.catalogue

import android.app.Activity
import android.media.AudioManager
import android.util.Log
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * The touches he expects on a video, the way YouTube does them.
 *
 * One tap brings the controls out, a double tap on a side jumps ten seconds,
 * a sideways drag scrubs the film, and an up or down drag on the left half
 * changes the brightness while the same drag on the right half changes the
 * sound. Every one of them says what it did in a small word on screen.
 */
@OptIn(UnstableApi::class)
@Composable
fun PlayerGestureLayer(
    engine: ExoPlayer,
    onTap: () -> Unit,
    onHud: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val audio = remember(context) { context.getSystemService(AudioManager::class.java) }

    Box(
        modifier
            .pointerInput(engine) {
                detectTapGestures(
                    onTap = { onTap() },
                    onDoubleTap = { offset ->
                        val third = size.width / 3f
                        when {
                            offset.x < third -> {
                                engine.seekTo((engine.currentPosition - SEEK_STEP_MS).coerceAtLeast(0L))
                                Log.w("Zovera", "touch: double tap left, now ${engine.currentPosition}")
                                onHud("‏-10 ثانية")
                            }
                            offset.x > size.width - third -> {
                                engine.seekTo(engine.currentPosition + SEEK_STEP_MS)
                                Log.w("Zovera", "touch: double tap right, now ${engine.currentPosition}")
                                onHud("‏+10 ثانية")
                            }
                            else -> onTap()
                        }
                    },
                )
            }
            .pointerInput(engine) {
                var mode = NONE
                var startX = 0f
                var totalX = 0f
                var totalY = 0f
                var scrubFrom = 0L
                var volumeFrom = 0
                var brightnessFrom = 0.5f

                detectDragGestures(
                    onDragStart = { offset ->
                        mode = NONE
                        startX = offset.x
                        totalX = 0f
                        totalY = 0f
                        scrubFrom = engine.currentPosition
                        volumeFrom = audio?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 0
                        brightnessFrom = activity?.window?.attributes?.screenBrightness?.takeIf { it >= 0f } ?: 0.5f
                    },
                    onDrag = { change, amount ->
                        change.consume()
                        totalX += amount.x
                        totalY += amount.y
                        if (mode == NONE) {
                            if (abs(totalX) < TOUCH_SLOP && abs(totalY) < TOUCH_SLOP) return@detectDragGestures
                            mode = when {
                                abs(totalX) > abs(totalY) -> SCRUB
                                startX < size.width / 2f -> BRIGHTNESS
                                else -> VOLUME
                            }
                        }
                        when (mode) {
                            SCRUB -> {
                                val duration = engine.duration
                                if (duration > 0) {
                                    val delta = (totalX / size.width * SCRUB_SPAN_MS).toLong()
                                    val target = (scrubFrom + delta).coerceIn(0L, duration)
                                    engine.seekTo(target)
                                    Log.w("Zovera", "touch: scrub to $target")
                                    onHud(clock(target))
                                }
                            }
                            BRIGHTNESS -> {
                                val level = (brightnessFrom - totalY / size.height * 1.0f).coerceIn(0.02f, 1f)
                                val window = activity?.window
                                if (window != null) {
                                    val attrs = window.attributes
                                    attrs.screenBrightness = level
                                    window.attributes = attrs
                                }
                                Log.w("Zovera", "touch: brightness ${(level * 100).roundToInt()}")
                                onHud("السطوع ${(level * 100).roundToInt()}%")
                            }
                            VOLUME -> {
                                val manager = audio
                                if (manager != null) {
                                    val max = manager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                                    val step = (-totalY / size.height * max).roundToInt()
                                    val level = (volumeFrom + step).coerceIn(0, max)
                                    manager.setStreamVolume(AudioManager.STREAM_MUSIC, level, 0)
                                    Log.w("Zovera", "touch: volume $level of $max")
                                    onHud("الصوت ${(level * 100 / max)}%")
                                }
                            }
                        }
                    },
                    onDragEnd = { mode = NONE },
                    onDragCancel = { mode = NONE },
                )
            },
    )
}

private const val SEEK_STEP_MS = 10_000L
private const val SCRUB_SPAN_MS = 90_000f
private const val TOUCH_SLOP = 18f
private const val NONE = 0
private const val SCRUB = 1
private const val BRIGHTNESS = 2
private const val VOLUME = 3

internal fun clock(ms: Long): String {
    val total = (ms.coerceAtLeast(0L)) / 1000
    val hours = total / 3600
    val minutes = (total % 3600) / 60
    val seconds = total % 60
    return if (hours > 0) "%d:%02d:%02d".format(hours, minutes, seconds)
    else "%d:%02d".format(minutes, seconds)
}
