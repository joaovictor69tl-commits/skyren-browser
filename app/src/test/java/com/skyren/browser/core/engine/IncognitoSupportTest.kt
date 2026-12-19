package com.skyren.browser.core.engine

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IncognitoSupportTest {
    @Test
    fun multiProfileSupportEnablesIncognitoMode() {
        assertTrue(isIncognitoModeAvailable(multiProfileSupported = true))
    }

    @Test
    fun missingMultiProfileSupportDisablesIncognitoMode() {
        assertFalse(isIncognitoModeAvailable(multiProfileSupported = false))
    }
}
