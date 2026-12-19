package com.zovera.tv.data.providers

import android.content.Context
import android.util.Log
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * The home list, kept on the phone.
 *
 * A home screen that empties because a source had a bad day reads as "the app
 * broke", and the person holding the phone has no way to tell the difference.
 * So the last list that actually arrived is written here and shown again when
 * the sources answer nothing: old posters are better than an empty screen, and
 * the screen says nothing about where they came from either way.
 *
 * Only what a card needs is written. Streams are never kept: a stream address
 * is signed and short-lived, and a stale one would play nothing.
 */
object HomeCache {

    private const val FILE = "home-list.json"
    private const val VERSION = 1

    /** Enough for a home screen to scroll a long way without a big file. */
    private const val MAX_WORKS = 300

    /** A work keeps a handful of source rows; the rest only make the file heavy. */
    private const val MAX_ROWS = 4

    fun read(context: Context): List<Work> {
        val file = File(context.filesDir, FILE)
        if (!file.exists()) return emptyList()
        val text = runCatching { file.readText() }.getOrNull() ?: return emptyList()
        return runCatching {
            val root = JSONObject(text)
            if (root.optInt("v") != VERSION) return emptyList()
            val works = root.optJSONArray("works") ?: return emptyList()
            (0 until works.length()).mapNotNull { index ->
                workOf(works.optJSONObject(index))
            }
        }.getOrElse { error ->
            Log.w("Zovera", "home cache: unreadable, ignoring it: ${error.message}")
            emptyList()
        }
    }

    fun write(context: Context, works: List<Work>) {
        if (works.isEmpty()) return
        runCatching {
            val array = JSONArray()
            works.take(MAX_WORKS).forEach { array.put(jsonOf(it)) }
            val root = JSONObject().put("v", VERSION).put("works", array)
            // Written beside the real file and moved into place, so a phone that
            // dies mid-write leaves the previous list intact rather than half of one.
            val target = File(context.filesDir, FILE)
            val temp = File(context.filesDir, "$FILE.tmp")
            temp.writeText(root.toString())
            if (!temp.renameTo(target)) {
                target.delete()
                temp.renameTo(target)
            }
            Log.w("Zovera", "home cache: kept ${minOf(works.size, MAX_WORKS)} works")
        }.onFailure { error ->
            Log.w("Zovera", "home cache: could not write: ${error.message}")
        }
    }

    private fun jsonOf(work: Work): JSONObject = JSONObject()
        .put("id", work.id)
        .put("t", work.title)
        .put("y", work.year)
        .put("k", work.kind.name)
        .put("p", work.poster)
        .put("u", work.pageUrl)
        .put("r", JSONArray().apply {
            work.rows.take(MAX_ROWS).forEach { row ->
                put(
                    JSONObject()
                        .put("t", row.title)
                        .put("u", row.url)
                        .put("s", row.source)
                        .put("k", row.kind.name)
                        .put("y", row.year)
                        .put("p", row.poster)
                )
            }
        })

    private fun workOf(json: JSONObject?): Work? {
        if (json == null) return null
        val id = json.optString("id")
        val title = json.optString("t")
        if (id.isBlank() || title.isBlank()) return null
        val rows = json.optJSONArray("r")
        return Work(
            id = id,
            title = title,
            year = json.optString("y"),
            kind = kindOf(json.optString("k")),
            poster = json.optString("p"),
            pageUrl = json.optString("u"),
            rows = if (rows == null) emptyList() else (0 until rows.length()).mapNotNull { index ->
                val row = rows.optJSONObject(index) ?: return@mapNotNull null
                val rowTitle = row.optString("t")
                val rowUrl = row.optString("u")
                if (rowTitle.isBlank() || rowUrl.isBlank()) return@mapNotNull null
                TitleRow(
                    title = rowTitle,
                    url = rowUrl,
                    source = row.optString("s"),
                    kind = kindOf(row.optString("k")),
                    year = row.optString("y"),
                    poster = row.optString("p")
                )
            }
        )
    }

    private fun kindOf(name: String): Work.Kind =
        runCatching { Work.Kind.valueOf(name) }.getOrDefault(Work.Kind.UNKNOWN)
}
