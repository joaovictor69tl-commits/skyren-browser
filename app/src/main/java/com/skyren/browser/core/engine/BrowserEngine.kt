package com.skyren.browser.core.engine

/**
 * Small capability contract between browser state and a concrete rendering engine.
 * Android classes stay outside this contract so browser policy can be JVM-tested.
 */
interface BrowserEngine {
    fun load(url: String)

    fun goBack(): Boolean

    fun goForward(): Boolean

    fun reload()

    fun stopLoading()

    fun destroy()
}

/** Creates a fresh engine instance for a tab; destroyed instances must never be reused. */
fun interface BrowserEngineFactory {
    fun create(tabId: String): BrowserEngine
}
