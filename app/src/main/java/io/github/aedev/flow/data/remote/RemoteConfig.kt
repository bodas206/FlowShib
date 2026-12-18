/*
 * Copyright (C) 2025-2026 Flow | A-EDev
 *
 * This file is part of Flow (https://github.com/A-EDev/Flow).
 */

package io.github.aedev.flow.data.remote

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Values the app takes from the server instead of the build: the mark, and any
 * switch that has to change without a release.
 *
 * The fetch is best effort and nothing waits for it. The app opens on what it
 * has bundled, asks the server in the background with a short timeout, keeps
 * the last answer on the device, and uses it from the next launch onward. A
 * server that is down, paused, slow or answering nonsense changes nothing and
 * shows nothing: there is no error state here, only bundled values.
 */
object RemoteConfig {

    /** The one address to change when a real backend replaces this one. */
    const val ADDRESS: String =
        "https://mpexlfpvikqqjrthgqtb.supabase.co/storage/v1/object/public/app/config.json"

    private const val PREFS = "flowshib-remote-config"
    private const val KEY = "last-good"
    private const val TIMEOUT_MS = 3_500

    /**
     * The keys, fixed from the first release: renaming one later costs a
     * release, so they are named for what they hold and nothing else.
     *
     * schemaVersion   int    which shape this file is
     * updatedAt       string when the file last changed
     * logoUrl         string the mark to draw; empty means the bundled one
     * flags           object named switches, all off unless listed true
     * content.metadataUrl  string|null where the catalogue metadata lives
     */
    data class Values(
        val schemaVersion: Int = 0,
        val logoUrl: String = "",
        val flags: Map<String, Boolean> = emptyMap(),
        val metadataUrl: String = "",
    ) {
        val isUsable: Boolean get() = schemaVersion > 0
    }

    /** What the interface reads. Bundled values until a server answer arrives. */
    var current: Values by mutableStateOf(Values())
        private set

    /** Reads the last good answer from the device, so a cold start is instant. */
    fun prime(context: Context) {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)
            ?: return
        parse(raw)?.let { if (it.isUsable) current = it }
    }

    /** One attempt, in the background. Never throws, never blocks a screen. */
    suspend fun refresh(context: Context) {
        val body = withContext(Dispatchers.IO) {
            withTimeoutOrNull(TIMEOUT_MS.toLong() + 1_500L) {
                runCatching {
                    val connection = (URL(ADDRESS).openConnection() as HttpURLConnection).apply {
                        connectTimeout = TIMEOUT_MS
                        readTimeout = TIMEOUT_MS
                        requestMethod = "GET"
                        setRequestProperty("Cache-Control", "no-cache")
                        setRequestProperty("Accept", "application/json")
                    }
                    try {
                        if (connection.responseCode !in 200..299) return@runCatching null
                        connection.inputStream.bufferedReader().use { it.readText() }
                    } finally {
                        connection.disconnect()
                    }
                }.getOrNull()
            }
        } ?: return
        val parsed = parse(body) ?: return
        if (!parsed.isUsable) return
        current = parsed
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY, body).apply()
    }

    private fun parse(body: String): Values? = runCatching {
        val json = JSONObject(body)
        val flags = mutableMapOf<String, Boolean>()
        json.optJSONObject("flags")?.let { object_ ->
            for (key in object_.keys()) flags[key] = object_.optBoolean(key, false)
        }
        Values(
            schemaVersion = json.optInt("schemaVersion", 0),
            logoUrl = json.optString("logoUrl", "").trim(),
            flags = flags,
            metadataUrl = json.optJSONObject("content")?.optString("metadataUrl", "").orEmpty(),
        )
    }.getOrNull()

    /** A named switch, off unless the server said true. */
    fun flag(name: String): Boolean = current.flags[name] == true
}
