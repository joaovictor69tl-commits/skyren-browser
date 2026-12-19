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
}
