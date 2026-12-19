package com.skyren.browser.core.tabs

import com.skyren.browser.core.engine.BrowserEngine
import com.skyren.browser.core.engine.BrowserEngineException
import com.skyren.browser.core.engine.BrowserEngineFactory
import com.skyren.browser.core.engine.IncognitoProfileCleaner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotSame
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
    fun leastRecentlyUsedBackgroundEngineIsEvictedFirst() {
        val factory = RecordingFactory()
        val manager = manager(factory, MemorySessionStore(), maxLive = 2)
        val first = manager.openTab("https://one.example")
        val second = manager.openTab("https://two.example")
        manager.activate(first.id)

        manager.openTab("https://three.example")

        assertFalse(factory.engines[first.id]?.destroyed == true)
        assertTrue(factory.engines[second.id]?.destroyed == true)
        assertEquals(2, manager.liveEngineCount())
    }

    @Test
    fun releasedEnginesCanBeRecreatedFromPersistedMetadata() {
        val factory = RecordingFactory()
        val store = MemorySessionStore()
        val manager = manager(factory, store)
        val tab = manager.openTab("https://restore.example")
        val originalEngine = factory.engines[tab.id]

        manager.releaseEngines()

        assertTrue(originalEngine?.destroyed == true)
        assertEquals(0, manager.liveEngineCount())
        assertEquals(tab.id, manager.activeId())

        val recreatedEngine = manager.activate(tab.id)

        assertNotSame(originalEngine, recreatedEngine)
        assertEquals("https://restore.example", factory.lastLoadedUrl)
        assertEquals(1, manager.liveEngineCount())
    }

    @Test
    fun forgottenRendererCanBeRecreatedWithoutLosingTabMetadata() {
        val factory = RecordingFactory()
        val manager = manager(factory, MemorySessionStore())
        val tab = manager.openTab("https://renderer-gone.example")
        val originalEngine = factory.engines[tab.id]

        manager.forgetRenderer(tab.id)

        assertEquals(0, manager.liveEngineCount())
        assertEquals(tab.id, manager.activeId())
        assertEquals("https://renderer-gone.example", manager.snapshots().single().url)

        val recreatedEngine = manager.activate(tab.id)

        assertNotSame(originalEngine, recreatedEngine)
        assertEquals(1, manager.liveEngineCount())
        assertEquals("https://renderer-gone.example", factory.lastLoadedUrl)
    }

    @Test
    fun failedNewTabLoadRollsBackTabAndActiveSelection() {
        val factory = RecordingFactory()
        val store = MemorySessionStore()
        val manager = manager(factory, store)
        val first = manager.openTab("https://one.example")
        factory.failNextLoad = true

        val failure = runCatching { manager.openTab("https://broken.example") }.exceptionOrNull()

        assertTrue(failure is BrowserEngineException)
        assertEquals(listOf(first.id), manager.snapshots().map { it.id })
        assertEquals(first.id, manager.activeId())
        assertEquals(listOf(first.id), store.savedTabs.map { it.id })
        assertEquals(1, manager.liveEngineCount())
        assertTrue(factory.lastCreatedEngine?.destroyed == true)
    }

    @Test
    fun failedEngineCreationRollsBackNewTab() {
        val factory = RecordingFactory()
        val store = MemorySessionStore()
        val manager = manager(factory, store)
        factory.failNextCreate = true

        val failure = runCatching { manager.openTab("https://factory-failure.example") }.exceptionOrNull()

        assertTrue(failure is BrowserEngineException)
        assertTrue(manager.snapshots().isEmpty())
        assertNull(manager.activeId())
        assertTrue(store.savedTabs.isEmpty())
        assertEquals(0, manager.liveEngineCount())
    }

    @Test
    fun failedRestoredTabLoadDisposesRendererAndKeepsTabMetadata() {
        val factory = RecordingFactory()
        factory.failNextLoad = true
        val store =
            MemorySessionStore(
                listOf(BrowserTabSnapshot("restored", "https://restore-failure.example")),
                activeId = "restored",
            )
        val manager = manager(factory, store)

        val failure = runCatching { manager.activate("restored") }.exceptionOrNull()

        assertTrue(failure is BrowserEngineException)
        assertEquals(listOf("restored"), manager.snapshots().map { it.id })
        assertEquals("restored", manager.activeId())
        assertEquals(0, manager.liveEngineCount())
        assertTrue(factory.lastCreatedEngine?.destroyed == true)
    }

    @Test
    fun closeTabDestroysRendererEvenWhenStoppingFails() {
        val factory = RecordingFactory()
        val manager = manager(factory, MemorySessionStore())
        val tab = manager.openTab("https://close.example")
        val engine = factory.engines[tab.id]
        engine?.failStop = true

        manager.closeTab(tab.id)

        assertTrue(engine?.destroyed == true)
        assertTrue(manager.snapshots().isEmpty())
        assertEquals(0, manager.liveEngineCount())
    }

    @Test
    fun releaseEnginesContinuesCleanupAfterRendererFailure() {
        val factory = RecordingFactory()
        val manager = manager(factory, MemorySessionStore())
        val first = manager.openTab("https://one.example")
        val firstEngine = factory.engines[first.id]
        val second = manager.openTab("https://two.example")
        val secondEngine = factory.engines[second.id]
        firstEngine?.failStop = true

        manager.releaseEngines()

        assertTrue(firstEngine?.destroyed == true)
        assertTrue(secondEngine?.destroyed == true)
        assertEquals(0, manager.liveEngineCount())
        assertEquals(second.id, manager.activeId())
    }

    @Test
    fun incognitoTabsAreNeverWrittenToSessionStore() {
        val store = MemorySessionStore()
        val factory = RecordingFactory()
        val manager = manager(factory, store)
        manager.openTab("https://private.example", isIncognito = true)

        assertTrue(factory.lastCreatedIncognito)
        assertTrue(store.savedTabs.isEmpty())
        assertNull(store.savedActiveTabId)
    }

    @Test
    fun incognitoActivationDoesNotPersistPrivateActiveId() {
        val store = MemorySessionStore()
        val manager = manager(RecordingFactory(), store)
        val normal = manager.openTab("https://normal.example")
        val privateTab = manager.openTab("https://private.example", isIncognito = true)

        assertEquals(privateTab.id, manager.activeId())
        assertEquals(listOf(normal.id), store.savedTabs.map { it.id })
        assertNull(store.savedActiveTabId)

        manager.closeTab(privateTab.id)

        assertEquals(normal.id, manager.activeId())
        assertEquals(normal.id, store.savedActiveTabId)
    }

    @Test
    fun evictedIncognitoRendererIsRecreatedAsIncognito() {
        val factory = RecordingFactory()
        val manager = manager(factory, MemorySessionStore(), maxLive = 1)
        val first = manager.openTab("https://first.private", isIncognito = true)
        manager.openTab("https://second.private", isIncognito = true)

        manager.activate(first.id)

        assertTrue(factory.lastCreatedIncognito)
        assertEquals(1, manager.liveEngineCount())
    }

    @Test
    fun closingLastIncognitoTabClearsProfileAfterDestroyingItsRenderer() {
        val factory = RecordingFactory()
        var cleanupCount = 0
        val cleaner =
            IncognitoProfileCleaner {
                cleanupCount += 1
                assertTrue(
                    factory.engines.values
                        .filter { it.isIncognito }
                        .all { it.destroyed },
                )
            }
        val manager =
            BrowserTabManager(factory, MemorySessionStore(), incognitoProfileCleaner = cleaner) {
                "tab-" + factory.nextId++
            }
        val tab = manager.openTab("https://private.example", isIncognito = true)

        manager.closeTab(tab.id)

        assertEquals(1, cleanupCount)
        assertTrue(factory.engines[tab.id]?.destroyed == true)
    }

    @Test
    fun closingIncognitoTabKeepsSharedProfileUntilTheLastPrivateTabCloses() {
        val factory = RecordingFactory()
        var cleanupCount = 0
        val cleaner = IncognitoProfileCleaner { cleanupCount += 1 }
        val manager =
            BrowserTabManager(factory, MemorySessionStore(), incognitoProfileCleaner = cleaner) {
                "tab-" + factory.nextId++
            }
        val first = manager.openTab("https://one.private", isIncognito = true)
        val second = manager.openTab("https://two.private", isIncognito = true)

        manager.closeTab(first.id)

        assertEquals(0, cleanupCount)
        assertTrue(factory.engines[first.id]?.destroyed == true)

        manager.closeTab(second.id)

        assertEquals(1, cleanupCount)
        assertTrue(factory.engines[second.id]?.destroyed == true)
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

    @Test
    fun closingInactiveTabDoesNotChangeActiveTab() {
        val manager = manager(RecordingFactory(), MemorySessionStore())
        val first = manager.openTab("https://one.example")
        val second = manager.openTab("https://two.example")

        manager.closeTab(first.id)

        assertEquals(second.id, manager.activeId())
        assertEquals(listOf(second.id), manager.snapshots().map { it.id })
        assertEquals(1, manager.liveEngineCount())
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
        var failNextLoad = false
        var failNextCreate = false
        var lastCreatedIncognito = false
        var lastCreatedEngine: FakeEngine? = null

        override fun create(
            tabId: String,
            isIncognito: Boolean,
        ): BrowserEngine {
            lastCreatedIncognito = isIncognito
            if (failNextCreate) {
                failNextCreate = false
                throw BrowserEngineException(
                    "Simulated renderer factory failure",
                    IllegalStateException("Renderer factory unavailable"),
                )
            }
            return FakeEngine(isIncognito).also {
                engines[tabId] = it
                lastCreatedEngine = it
            }
        }

        inner class FakeEngine(
            val isIncognito: Boolean,
        ) : BrowserEngine {
            var destroyed = false
            var failStop = false

            override fun load(url: String) {
                if (failNextLoad) {
                    failNextLoad = false
                    throw BrowserEngineException(
                        "Simulated renderer startup failure",
                        IllegalStateException("Renderer startup failed"),
                    )
                }
                lastLoadedUrl = url
            }

            override fun goBack(): Boolean = false

            override fun goForward(): Boolean = false

            override fun reload() = Unit

            override fun stopLoading() {
                if (failStop) {
                    throw BrowserEngineException("Simulated stop failure")
                }
            }

            override fun destroy() {
                destroyed = true
            }
        }
    }
}
