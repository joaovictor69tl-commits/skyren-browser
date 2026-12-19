package com.skyren.browser.core.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BrowserDataStoreTest {
    @Test
    fun historyAndBookmarksAcceptOnlyHttpSchemes() {
        assertEquals("https://example.com/", normalizeHttpUrl("HTTPS://EXAMPLE.COM:443"))
        assertNull(normalizeHttpUrl("file:///sdcard/private.txt"))
        assertNull(normalizeHttpUrl("javascript:alert(1)"))
        assertNull(normalizeHttpUrl("data:text/plain,hello"))
    }

    @Test
    fun urlNormalizationRemovesFragmentAndDefaultPort() {
        assertEquals(
            "https://example.com/path?q=one",
            normalizeHttpUrl("HTTPS://Example.COM:443/path?q=one#section"),
        )
    }

    @Test
    fun urlNormalizationKeepsNonDefaultPortAndQuery() {
        assertEquals(
            "http://example.com:8080/path?a=1",
            normalizeHttpUrl("http://EXAMPLE.com:8080/path?a=1#top"),
        )
    }

    @Test
    fun invalidAndHostlessUrlsAreRejected() {
        assertNull(normalizeHttpUrl(""))
        assertNull(normalizeHttpUrl("https:///missing-host"))
        assertNull(normalizeHttpUrl("not a url"))
    }

    @Test
    fun historyIgnoresInvalidUrlsAndConsecutiveDuplicates() {
        val initial = listOf(BrowserEntry("https://example.com/", "Example"))
        assertEquals(
            initial,
            updatedHistoryEntries(initial, BrowserEntry("file:///private", "Private")),
        )
        assertEquals(
            initial,
            updatedHistoryEntries(initial, BrowserEntry("HTTPS://EXAMPLE.COM:443/#top", "Updated")),
        )
    }

    @Test
    fun historyKeepsNonConsecutiveVisitsAndEnforcesLimit() {
        val initial =
            listOf(
                BrowserEntry("https://two.example", "Two"),
                BrowserEntry("https://one.example", "One"),
            )
        val updated = updatedHistoryEntries(initial, BrowserEntry("https://one.example", "One again"), limit = 3)
        assertEquals(3, updated.size)
        assertEquals("https://one.example", updated.first().url)
        assertEquals("https://two.example", updated[1].url)
    }

    @Test
    fun historyUsesNormalizedKeyForTrailingSlashDuplicatesButKeepsOriginalUrl() {
        val initial = listOf(BrowserEntry("https://example.com", "Example"))
        val updated = updatedHistoryEntries(initial, BrowserEntry("https://example.com/", "Example slash"))
        assertEquals(initial, updated)
    }

    @Test
    fun historyPreservesTrailingSlashInPathAndOriginalHostCase() {
        val entry = BrowserEntry("https://EXAMPLE.com/pasta/", "Pasta")
        val updated = updatedHistoryEntries(emptyList(), entry)
        assertEquals(entry, updated.single())
    }

    @Test
    fun bookmarksPreserveOriginalUrlWhileComparingNormalizedDuplicates() {
        val original = BrowserEntry("HTTPS://EXAMPLE.COM/pasta/", "Pasta")
        val added = toggledBookmarkEntries(emptyList(), original)
        assertEquals(original, added?.first?.single())
        val duplicate =
            toggledBookmarkEntries(
                added?.first.orEmpty(),
                BrowserEntry("https://example.com/pasta/", "Other"),
            )
        assertEquals(emptyList<BrowserEntry>(), duplicate?.first)
        assertEquals(false, duplicate?.second)
    }

    @Test
    fun bookmarksNormalizeDuplicatesAndUseHostWhenTitleIsEmpty() {
        val existing = listOf(BrowserEntry("https://EXAMPLE.com:443/#old", "Old title"))
        val removed = toggledBookmarkEntries(existing, BrowserEntry("https://example.com", ""))
        assertEquals(emptyList<BrowserEntry>(), removed?.first)
        assertEquals(false, removed?.second)

        val added = toggledBookmarkEntries(emptyList(), BrowserEntry("HTTPS://Example.com:443", ""))
        assertEquals(
            BrowserEntry("HTTPS://Example.com:443", "Example.com"),
            added?.first?.single(),
        )
        assertEquals(true, added?.second)
    }

    @Test
    fun bookmarksRejectInvalidSchemes() {
        assertNull(toggledBookmarkEntries(emptyList(), BrowserEntry("javascript:alert(1)", "Bad")))
    }

    @Test
    fun historyItemCanBeRemovedByNormalizedUrl() {
        val entries =
            listOf(
                BrowserEntry("https://example.com:443/#new", "Example"),
                BrowserEntry("https://other.example", "Other"),
            )
        assertEquals(
            listOf(BrowserEntry("https://other.example", "Other")),
            withoutHistoryEntry(entries, "https://EXAMPLE.com"),
        )
    }
}
