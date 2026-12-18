package com.skyren.browser.core.data

import android.content.SharedPreferences
import androidx.core.content.edit
import org.json.JSONArray
import org.json.JSONObject

data class BrowserEntry(
    val url: String,
    val title: String,
)

class BrowserDataStore(
    private val preferences: SharedPreferences,
) {
    fun bookmarks(): List<BrowserEntry> = readEntries(KEY_BOOKMARKS)

    fun history(): List<BrowserEntry> = readEntries(KEY_HISTORY)

    fun isBookmarked(url: String): Boolean = bookmarks().any { it.url == url }

    fun toggleBookmark(entry: BrowserEntry): Boolean {
        val entries = bookmarks().toMutableList()
        val removed = entries.removeAll { it.url == entry.url }
        if (!removed) entries.add(0, entry)
        writeEntries(KEY_BOOKMARKS, entries)
        return !removed
    }

    fun addHistory(entry: BrowserEntry) {
        if (entry.url.isBlank()) return
        val entries = history().filterNot { it.url == entry.url }.toMutableList()
        entries.add(0, entry)
        writeEntries(KEY_HISTORY, entries.take(MAX_HISTORY_ENTRIES))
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
