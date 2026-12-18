package com.skyren.browser.core.tabs

import android.content.SharedPreferences
import androidx.core.content.edit

/**
 * Persists only ordinary-tab metadata. It deliberately does not persist WebView state,
 * page contents, cookies, cache, form data or any incognito tab metadata.
 */
class SharedPreferencesTabSessionStore(
    private val preferences: SharedPreferences,
) : TabSessionStore {
    override fun read(): List<BrowserTabSnapshot> {
        val ids =
            preferences
                .getString(KEY_TAB_IDS, null)
                ?.split(ENTRY_SEPARATOR)
                ?.filter(String::isNotBlank)
                .orEmpty()

        return ids.mapNotNull { id ->
            val url =
                preferences.getString(tabKey(id, KEY_URL_SUFFIX), null)
                    ?: return@mapNotNull null
            BrowserTabSnapshot(
                id = id,
                url = url,
                title = preferences.getString(tabKey(id, KEY_TITLE_SUFFIX), "").orEmpty(),
            )
        }
    }

    override fun readActiveTabId(): String? {
        return preferences.getString(KEY_ACTIVE_TAB_ID, null)
    }

    override fun write(
        tabs: List<BrowserTabSnapshot>,
        activeTabId: String?,
    ) {
        val ordinaryTabs = tabs.filterNot { it.isIncognito }
        preferences.edit {
            clear()
            putString(KEY_TAB_IDS, ordinaryTabs.joinToString(ENTRY_SEPARATOR) { it.id })
            ordinaryTabs.forEach { tab ->
                putString(tabKey(tab.id, KEY_URL_SUFFIX), tab.url)
                putString(tabKey(tab.id, KEY_TITLE_SUFFIX), tab.title)
            }
            if (activeTabId != null && ordinaryTabs.any { it.id == activeTabId }) {
                putString(KEY_ACTIVE_TAB_ID, activeTabId)
            }
        }
    }

    companion object {
        private const val KEY_TAB_IDS = "tabs.ids"
        private const val KEY_ACTIVE_TAB_ID = "tabs.active"
        private const val KEY_URL_SUFFIX = ".url"
        private const val KEY_TITLE_SUFFIX = ".title"
        private const val ENTRY_SEPARATOR = "\n"

        private fun tabKey(
            id: String,
            suffix: String,
        ): String = "tab.$id$suffix"
    }
}
