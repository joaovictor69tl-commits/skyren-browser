package com.skyren.browser.core.search

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BrowserInputResolverTest {
    @Test fun blankInputIsRejected() {
        assertTrue(BrowserInputResolver.resolve("   ", SearchEngine.GOOGLE) is BrowserInputResult.Invalid)
    }

    @Test fun explicitHttpsUrlIsPreserved() {
        val result = BrowserInputResolver.resolve("https://example.com/path?q=one", SearchEngine.GOOGLE)
        assertEquals(BrowserInputResult.Navigate("https://example.com/path?q=one"), result)
    }

    @Test fun bareDomainGetsHttps() {
        val result = BrowserInputResolver.resolve("example.com", SearchEngine.GOOGLE)
        assertEquals(BrowserInputResult.Navigate("https://example.com"), result)
    }

    @Test fun localhostWithPortIsTreatedAsAddress() {
        val result = BrowserInputResolver.resolve("localhost:8080", SearchEngine.GOOGLE)
        assertEquals(BrowserInputResult.Navigate("https://localhost:8080"), result)
    }

    @Test fun phraseUsesSelectedSearchEngine() {
        val result = BrowserInputResolver.resolve("gatos pretos", SearchEngine.DUCKDUCKGO)
        assertEquals(BrowserInputResult.Search("https://duckduckgo.com/?q=gatos+pretos"), result)
    }

    @Test fun unsupportedSchemesAreRejected() {
        val result = BrowserInputResolver.resolve("javascript:alert(1)", SearchEngine.GOOGLE)
        assertTrue(result is BrowserInputResult.Invalid)
    }

    @Test fun credentialsInUrlAreRejected() {
        val result = BrowserInputResolver.resolve("https://user:pass@example.com", SearchEngine.GOOGLE)
        assertTrue(result is BrowserInputResult.Invalid)
    }

    @Test fun invalidPortIsRejected() {
        val result = BrowserInputResolver.resolve("https://example.com:99999", SearchEngine.GOOGLE)
        assertTrue(result is BrowserInputResult.Invalid)
    }

    @Test fun queryWithPunctuationRemainsSearchText() {
        val result = BrowserInputResolver.resolve("como funciona? Kotlin + Android", SearchEngine.GOOGLE)
        assertEquals(
            BrowserInputResult.Search("https://www.google.com/search?q=como+funciona%3F+Kotlin+%2B+Android"),
            result,
        )
    }
}
