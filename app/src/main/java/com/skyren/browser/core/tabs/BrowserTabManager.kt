package com.skyren.browser.core.tabs

import com.skyren.browser.core.engine.BrowserEngine
import com.skyren.browser.core.engine.BrowserEngineFactory
import java.util.UUID

/** Metadata only: renderer state, cookies, cache and page contents are not serialized. */
data class BrowserTabSnapshot(
    val id: String,
    val url: String,
    val title: String = "",
    val isIncognito: Boolean = false,
)

interface TabSessionStore {
    fun read(): List<BrowserTabSnapshot>

    fun readActiveTabId(): String? = null

    fun write(
        tabs: List<BrowserTabSnapshot>,
        activeTabId: String?,
    )
}

/** Owns tab metadata and a bounded set of live browser-engine instances. */
class BrowserTabManager(
    private val engineFactory: BrowserEngineFactory,
    private val sessionStore: TabSessionStore,
    private val maxLiveEngines: Int = DEFAULT_MAX_LIVE_ENGINES,
    private val idGenerator: () -> String = { UUID.randomUUID().toString() },
) {
    private val tabs = linkedMapOf<String, BrowserTabSnapshot>()
    private val liveEngines = linkedMapOf<String, BrowserEngine>()
    private var activeTabId: String? = null

    init {
        require(maxLiveEngines > 0) { "maxLiveEngines must be positive" }
        sessionStore.read().filterNot { it.isIncognito }.forEach { tabs[it.id] = it }
        activeTabId = sessionStore.readActiveTabId()?.takeIf(tabs::containsKey)
    }

    fun snapshots(): List<BrowserTabSnapshot> = tabs.values.toList()

    fun activeId(): String? = activeTabId

    fun liveEngineCount(): Int = liveEngines.size

    fun openTab(
        url: String,
        isIncognito: Boolean = false,
    ): BrowserTabSnapshot {
        require(url.isNotBlank()) { "A tab URL cannot be blank" }
        val tab = BrowserTabSnapshot(id = idGenerator(), url = url, isIncognito = isIncognito)
        tabs[tab.id] = tab
        try {
            activate(tab.id)
        } catch (failure: RuntimeException) {
            tabs.remove(tab.id)
            persist()
            throw failure
        }
        return tab
    }

    fun activate(tabId: String): BrowserEngine {
        val tab = requireNotNull(tabs[tabId]) { "Unknown tab: $tabId" }
        val existing = liveEngines[tabId]
        if (existing != null) {
            activeTabId = tabId
            touch(tabId, existing)
            persist()
            return existing
        }

        evictIfNeeded()
        val engine = engineFactory.create(tabId)
        try {
            engine.load(tab.url)
        } catch (failure: RuntimeException) {
            runCatching { engine.stopLoading() }
            runCatching { engine.destroy() }
            throw failure
        }
        liveEngines[tabId] = engine
        activeTabId = tabId
        persist()
        return engine
    }

    fun updatePage(
        tabId: String,
        url: String,
        title: String,
    ) {
        val current = requireNotNull(tabs[tabId]) { "Unknown tab: $tabId" }
        tabs[tabId] = current.copy(url = url, title = title)
        persist()
    }

    fun closeTab(tabId: String) {
        require(tabs.containsKey(tabId)) { "Unknown tab: $tabId" }
        liveEngines.remove(tabId)?.let { engine ->
            engine.stopLoading()
            engine.destroy()
        }
        tabs.remove(tabId)
        if (activeTabId == tabId) {
            activeTabId = tabs.keys.lastOrNull()
            activeTabId?.let(::activate)
        }
        persist()
    }

    /** Destroys renderers while retaining normal-tab metadata for process recreation. */
    fun releaseEngines() {
        liveEngines.values.forEach { engine ->
            engine.stopLoading()
            engine.destroy()
        }
        liveEngines.clear()
    }

    private fun evictIfNeeded() {
        if (liveEngines.size < maxLiveEngines) return
        val victimId = liveEngines.keys.firstOrNull { it != activeTabId } ?: liveEngines.keys.first()
        liveEngines.remove(victimId)?.let { engine ->
            engine.stopLoading()
            engine.destroy()
        }
    }

    private fun touch(
        tabId: String,
        engine: BrowserEngine,
    ) {
        liveEngines.remove(tabId)
        liveEngines[tabId] = engine
    }

    private fun persist() {
        sessionStore.write(
            tabs.values.filterNot { it.isIncognito },
            activeTabId?.takeIf { tabs[it]?.isIncognito == false },
        )
    }

    companion object {
        const val DEFAULT_MAX_LIVE_ENGINES = 3
    }
}
