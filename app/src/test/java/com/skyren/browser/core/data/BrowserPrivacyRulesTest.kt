package com.skyren.browser.core.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BrowserPrivacyRulesTest {
    @Test
    fun incognitoPagesAreExcludedFromHistory() {
        assertFalse(shouldRecordHistory(isIncognito = true))
        assertTrue(shouldRecordHistory(isIncognito = false))
    }

    @Test
    fun incognitoTabsCannotBeBookmarked() {
        assertFalse(canSaveBookmark(isIncognito = true))
        assertTrue(canSaveBookmark(isIncognito = false))
    }
}
