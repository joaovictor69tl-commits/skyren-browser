package com.skyren.browser.core.engine

const val INCOGNITO_PROFILE_NAME = "skyren_incognito"

fun interface IncognitoProfileCleaner {
    fun clearProfile()
}

const val INCOGNITO_UNAVAILABLE_MESSAGE =
    "O modo anônimo não está disponível porque este WebView não oferece suporte a perfis separados."

fun isIncognitoModeAvailable(multiProfileSupported: Boolean): Boolean = multiProfileSupported
