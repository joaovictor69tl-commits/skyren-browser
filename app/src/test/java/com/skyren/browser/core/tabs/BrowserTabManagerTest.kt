package com.skyren.browser.core.tabs

import com.skyren.browser.core.engine.BrowserEngine
import com.skyren.browser.core.engine.BrowserEngineFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BrowserTabManagerTest {
    @Test
    fun liveEngineCountNeverExceedsConfiguredLimit() {
        val factory = RecordingFactory()
        val manager = manager(factory, MemorySessionStore(), maxLive = 2)
        val first = manager.openTab("https://one.example")
        manager.openTab("https://two.example")
        manager.openTab("https://three.example")

        assertEquals(2, manager.liveEngineCount())
        assertTrue(factory.engines[first.id]?.destroyed == true)
    }

    @Test
    fun evictedTabCanBeRecreatedFromMetadata() {
        val factory = RecordingFactory()
        val manager = manager(factory, MemorySessionStore(), maxLive = 1)
        val first = manager.openTab("https://one.example")
        manager.openTab("https://two.example")
        val oldEngine = factory.engines[first.id]

        manager.activate(first.id)

        assertEquals("https://one.example", factory.lastLoadedUrl)
        assertFalse(oldEngine === factory.engines[first.id])
        assertEquals(1, manager.liveEngineCount())
    }

    @Test
    fun incognitoTabsAreNeverWrittenToSessionStore() {
        val store = MemorySessionStore()
        val manager = manager(RecordingFactory(), store)
        manager.openTab("https://private.example", isIncognito = true)

        assertTrue(store.savedTabs.isEmpty())
        assertNull(store.savedActiveTabId)
    }

    @Test
    fun restoredSessionDropsIncognitoMetadata() {
        val store =
            MemorySessionStore(
                listOf(
                    BrowserTabSnapshot("normal", "https://normal.example"),
                    BrowserTabSnapshot("private", "https://private.example", isIncognito = true),
                ),
            )
        val manager = manager(RecordingFactory(), store)

        assertEquals(listOf("normal"), manager.snapshots().map { it.id })
    }

    @Test
    fun restoresActiveTabIdWithoutCreatingRendererEagerly() {
        val store =
            MemorySessionStore(
                listOf(BrowserTabSnapshot("restored", "https://restore.example")),
                activeId = "restored",
            )
        val manager = manager(RecordingFactory(), store)

        assertEquals("restored", manager.activeId())
        assertEquals(0, manager.liveEngineCount())
    }

    @Test
    fun closingActiveTabSelectsLastRemainingTab() {
        val manager = manager(RecordingFactory(), MemorySessionStore())
        val first = manager.openTab("https://one.example")
        val second = manager.openTab("https://two.example")

        manager.closeTab(second.id)

        assertEquals(first.id, manager.activeId())
        assertEquals(1, manager.liveEngineCount())
        assertNull(manager.snapshots().firstOrNull { it.id == second.id })
    }

    private fun manager(
        factory: RecordingFactory,
        store: MemorySessionStore,
        maxLive: Int = BrowserTabManager.DEFAULT_MAX_LIVE_ENGINES,
    ) = BrowserTabManager(factory, store, maxLive) { "tab-" + factory.nextId++ }

    private class MemorySessionStore(
        initialTabs: List<BrowserTabSnapshot> = emptyList(),
        private val activeId: String? = null,
    ) : TabSessionStore {
        var savedTabs: List<BrowserTabSnapshot> = initialTabs
        var savedActiveTabId: String? = activeId

        override fun read(): List<BrowserTabSnapshot> = savedTabs

        override fun readActiveTabId(): String? = savedActiveTabId

        override fun write(
            tabs: List<BrowserTabSnapshot>,
            activeTabId: String?,
        ) {
            savedTabs = tabs
            savedActiveTabId = activeTabId
        }
    }

    private class RecordingFactory : BrowserEngineFactory {
        val engines = mutableMapOf<String, FakeEngine>()
        var nextId = 1
        var lastLoadedUrl: String? = null

        override fun create(tabId: String): BrowserEngine {
            return FakeEngine().also { engines[tabId] = it }
        }

        inner class FakeEngine : BrowserEngine {
            var destroyed = false

            override fun load(url: String) {
                lastLoadedUrl = url
            }

            override fun goBack(): Boolean = false

            override fun goForward(): Boolean = false

            override fun reload() = Unit

            override fun stopLoading() = Unit

            override fun destroy() {
                destroyed = true
            }
        }
    }
}
