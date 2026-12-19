package com.skyren.browser.core.data

import android.content.SharedPreferences
import androidx.core.content.edit
import org.json.JSONArray
import org.json.JSONObject
import java.net.URI

data class BrowserEntry(
    val url: String,
    val title: String,
)

class BrowserDataStore(
    private val preferences: SharedPreferences,
) {
    fun bookmarks(): List<BrowserEntry> = readEntries(KEY_BOOKMARKS)

    fun history(): List<BrowserEntry> = readEntries(KEY_HISTORY)

    fun isBookmarked(url: String): Boolean {
        val normalized = normalizeHttpUrl(url) ?: return false
        return bookmarks().any { normalizeHttpUrl(it.url) == normalized }
    }

    fun toggleBookmark(entry: BrowserEntry): Boolean {
        val update = toggledBookmarkEntries(bookmarks(), entry) ?: return false
        writeEntries(KEY_BOOKMARKS, update.first)
        return update.second
    }

    fun addHistory(entry: BrowserEntry) {
        val updated = updatedHistoryEntries(history(), entry)
        if (updated != history()) writeEntries(KEY_HISTORY, updated)
    }

    fun removeHistory(url: String) {
        val updated = withoutHistoryEntry(history(), url)
        if (updated != history()) writeEntries(KEY_HISTORY, updated)
    }

    fun clearHistory() {
        preferences.edit { remove(KEY_HISTORY) }
    }

    private fun readEntries(key: String): List<BrowserEntry> {
        val raw = preferences.getString(key, null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            (0 until array.length()).mapNotNull { index ->
                val item = array.optJSONObject(index) ?: return@mapNotNull null
                val url = item.optString("url")
                if (url.isBlank()) {
                    null
                } else {
                    BrowserEntry(url, item.optString("title"))
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun writeEntries(
        key: String,
        entries: List<BrowserEntry>,
    ) {
        val array = JSONArray()
        entries.forEach { entry ->
            val item = JSONObject()
            item.put("url", entry.url)
            item.put("title", entry.title)
            array.put(item)
        }
        preferences.edit { putString(key, array.toString()) }
    }

    companion object {
        private const val KEY_BOOKMARKS = "browser.bookmarks"
        private const val KEY_HISTORY = "browser.history"
        private const val MAX_HISTORY_ENTRIES = 500
    }
}

/** Canonical HTTP(S) URL used to reject unsafe schemes and compare saved entries. */
internal fun normalizeHttpUrl(rawUrl: String): String? {
    val uri = runCatching { URI(rawUrl.trim()) }.getOrNull() ?: return null
    val scheme = uri.scheme?.lowercase() ?: return null
    if (!isHttpScheme(scheme)) return null
    val host = uri.host?.lowercase()?.takeIf(String::isNotBlank) ?: return null
    return buildString {
        append(scheme)
        append("://")
        uri.rawUserInfo?.let { append(it).append('@') }
        appendNormalizedHost(host)
        appendNormalizedPort(scheme, uri.port)
        append(uri.rawPath?.ifEmpty { "/" } ?: "/")
        uri.rawQuery?.let { append('?').append(it) }
    }
}

private fun isHttpScheme(scheme: String): Boolean = scheme == "http" || scheme == "https"

private fun StringBuilder.appendNormalizedHost(host: String) {
    if (host.contains(':') && !host.startsWith("[")) {
        append('[').append(host).append(']')
    } else {
        append(host)
    }
}

private fun StringBuilder.appendNormalizedPort(scheme: String, port: Int) {
    val normalizedPort =
        when {
            scheme == "http" && port == 80 -> -1
            scheme == "https" && port == 443 -> -1
            else -> port
        }
    if (normalizedPort >= 0) append(':').append(normalizedPort)
}

internal fun updatedHistoryEntries(
    existing: List<BrowserEntry>,
    newEntry: BrowserEntry,
    limit: Int = 500,
): List<BrowserEntry> {
    require(limit > 0) { "History limit must be positive" }
    val normalized = normalizeHttpUrl(newEntry.url) ?: return existing
    if (existing.firstOrNull()?.let { normalizeHttpUrl(it.url) } == normalized) return existing
    return (listOf(BrowserEntry(normalized, newEntry.title)) + existing).take(limit)
}

internal fun toggledBookmarkEntries(
    existing: List<BrowserEntry>,
    newEntry: BrowserEntry,
): Pair<List<BrowserEntry>, Boolean>? {
    val normalized = normalizeHttpUrl(newEntry.url) ?: return null
    val remaining = existing.filterNot { normalizeHttpUrl(it.url) == normalized }
    if (remaining.size != existing.size) return remaining to false
    val host = URI(normalized).host.orEmpty()
    return (listOf(BrowserEntry(normalized, newEntry.title.ifBlank { host })) + existing) to true
}

internal fun withoutHistoryEntry(
    existing: List<BrowserEntry>,
    url: String,
): List<BrowserEntry> {
    val normalized = normalizeHttpUrl(url) ?: return existing
    return existing.filterNot { normalizeHttpUrl(it.url) == normalized }
}
