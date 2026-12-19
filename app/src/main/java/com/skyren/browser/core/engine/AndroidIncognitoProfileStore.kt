package com.skyren.browser.core.engine

import androidx.webkit.ProfileStore
import androidx.webkit.WebViewFeature
import java.util.logging.Level
import java.util.logging.Logger

/** Deletes only the dedicated private profile; it never touches the default WebView profile. */
class AndroidIncognitoProfileStore : IncognitoProfileCleaner {
    override fun clearProfile() {
        if (!isIncognitoModeAvailable(WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE))) {
            return
        }

        val profileStore = ProfileStore.getInstance()
        if (INCOGNITO_PROFILE_NAME !in profileStore.getAllProfileNames()) return

        try {
            profileStore.deleteProfile(INCOGNITO_PROFILE_NAME)
        } catch (failure: IllegalStateException) {
            logger.log(
                Level.WARNING,
                "The private WebView profile still has a live renderer; cleanup will retry on next app start.",
                failure,
            )
        }
    }

    private companion object {
        val logger: Logger = Logger.getLogger(AndroidIncognitoProfileStore::class.java.name)
    }
}
