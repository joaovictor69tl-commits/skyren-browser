package com.skyren.browser.core.engine

/**
 * Expected failure while creating or operating a browser renderer.
 *
 * Platform adapters must translate only understood platform failures into this type and retain
 * the original exception as the cause. Unexpected programming errors must not be wrapped.
 */
class BrowserEngineException(
    message: String,
    cause: Throwable? = null,
) : Exception(message, cause)

/**
 * Small capability contract between browser state and a concrete rendering engine.
 * Android classes stay outside this contract so browser policy can be JVM-tested.
 */
interface BrowserEngine {
    @Throws(BrowserEngineException::class)
    fun load(url: String)

    @Throws(BrowserEngineException::class)
    fun goBack(): Boolean

    @Throws(BrowserEngineException::class)
    fun goForward(): Boolean

    @Throws(BrowserEngineException::class)
    fun reload()

    @Throws(BrowserEngineException::class)
    fun stopLoading()

    @Throws(BrowserEngineException::class)
    fun destroy()
}

/** Creates a fresh engine instance for a tab; destroyed instances must never be reused. */
fun interface BrowserEngineFactory {
    @Throws(BrowserEngineException::class)
    fun create(
        tabId: String,
        isIncognito: Boolean,
    ): BrowserEngine
}
