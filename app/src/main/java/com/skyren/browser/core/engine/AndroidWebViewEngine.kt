package com.skyren.browser.core.engine

import android.annotation.SuppressLint
import android.net.http.SslError
import android.view.View
import android.view.ViewGroup
import android.webkit.DownloadListener
import android.webkit.RenderProcessGoneDetail
import android.webkit.SslErrorHandler
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature

/** UI-thread-only WebView adapter owned by exactly one browser tab. */
@SuppressLint("SetJavaScriptEnabled")
class AndroidWebViewEngine(
    context: android.content.Context,
    private val callbacks: Callbacks,
    private val isIncognito: Boolean = false,
) : BrowserEngine {
    interface Callbacks {
        fun onPageStarted(url: String)

        fun onPageFinished(
            url: String,
            title: String,
        )

        fun onProgress(progress: Int)

        fun onMainFrameError(message: String)

        fun onRendererGone()

        fun onDownloadRequested(
            url: String,
            userAgent: String,
            contentDisposition: String?,
            mimeType: String?,
        )
    }

    val webView: WebView = createWebView(context)

    init {
        webView.settings.apply {
            saveFormData = !isIncognito
            cacheMode = if (isIncognito) WebSettings.LOAD_NO_CACHE else WebSettings.LOAD_DEFAULT

            javaScriptEnabled = true
            domStorageEnabled = true
            loadsImagesAutomatically = true
            allowFileAccess = false
            allowContentAccess = false
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            javaScriptCanOpenWindowsAutomatically = false
            setSupportMultipleWindows(false)
            safeBrowsingEnabled = true
        }
        webView.webViewClient =
            object : WebViewClient() {
                override fun shouldOverrideUrlLoading(
                    view: WebView,
                    request: WebResourceRequest,
                ): Boolean {
                    val scheme = request.url.scheme?.lowercase()
                    return scheme != "http" && scheme != "https"
                }

                override fun onPageStarted(
                    view: WebView,
                    url: String,
                    favicon: android.graphics.Bitmap?,
                ) {
                    callbacks.onPageStarted(url)
                }

                override fun onPageFinished(
                    view: WebView,
                    url: String,
                ) {
                    callbacks.onPageFinished(url, view.title.orEmpty())
                }

                override fun onReceivedSslError(
                    view: WebView,
                    handler: SslErrorHandler,
                    error: SslError,
                ) {
                    handler.cancel()
                    callbacks.onMainFrameError("A conexão segura falhou. O SKYREN bloqueou esta página.")
                }

                override fun onRenderProcessGone(
                    view: WebView,
                    detail: RenderProcessGoneDetail,
                ): Boolean {
                    (view.parent as? ViewGroup)?.removeView(view)
                    view.destroy()
                    callbacks.onRendererGone()
                    return true
                }

                override fun onReceivedHttpError(
                    view: WebView,
                    request: WebResourceRequest,
                    response: WebResourceResponse,
                ) {
                    if (request.isForMainFrame) {
                        callbacks.onMainFrameError("O site respondeu com erro HTTP ${response.statusCode}.")
                    }
                }

                override fun onReceivedError(
                    view: WebView,
                    request: WebResourceRequest,
                    error: WebResourceError,
                ) {
                    if (request.isForMainFrame) {
                        callbacks.onMainFrameError(
                            "Não foi possível carregar esta página. Verifique sua conexão e tente novamente.",
                        )
                    }
                }
            }
        webView.setDownloadListener(
            DownloadListener { url, userAgent, contentDisposition, mimeType, _ ->
                if (url.startsWith("https://") || url.startsWith("http://")) {
                    callbacks.onDownloadRequested(url, userAgent, contentDisposition, mimeType)
                }
            },
        )
        webView.setOnLongClickListener {
            val hit = webView.hitTestResult
            val mediaUrl = hit.extra
            if (mediaUrl != null && isImageHitType(hit.type) && isHttpUrl(mediaUrl)) {
                callbacks.onDownloadRequested(
                    mediaUrl,
                    webView.settings.userAgentString,
                    null,
                    null,
                )
                true
            } else {
                false
            }
        }
        webView.webChromeClient =
            object : WebChromeClient() {
                override fun onProgressChanged(
                    view: WebView,
                    newProgress: Int,
                ) {
                    callbacks.onProgress(newProgress)
                }
            }
    }

    private fun createWebView(context: android.content.Context): WebView {
        if (!isIncognito) return WebView(context)
        if (WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE)) {
            val view = WebView(context)
            try {
                WebViewCompat.setProfile(view, INCOGNITO_PROFILE_NAME)
                view.importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
            } catch (failure: UnsupportedOperationException) {
                view.destroy()
                throw BrowserEngineException(INCOGNITO_UNAVAILABLE_MESSAGE, failure)
            }
            return view
        }
        throw BrowserEngineException(INCOGNITO_UNAVAILABLE_MESSAGE)
    }

    private fun isImageHitType(type: Int): Boolean =
        type == WebView.HitTestResult.IMAGE_TYPE ||
            type == WebView.HitTestResult.SRC_IMAGE_ANCHOR_TYPE

    private fun isHttpUrl(url: String?): Boolean =
        when (url?.substringBefore("://")) {
            "http", "https" -> true
            else -> false
        }

    override fun load(url: String) = safely("load") { webView.loadUrl(url) }

    override fun goBack(): Boolean =
        safely("go back") {
            if (webView.canGoBack()) {
                webView.goBack()
                true
            } else {
                false
            }
        }

    override fun goForward(): Boolean =
        safely("go forward") {
            if (webView.canGoForward()) {
                webView.goForward()
                true
            } else {
                false
            }
        }

    override fun reload() = safely("reload") { webView.reload() }

    override fun stopLoading() = safely("stop loading") { webView.stopLoading() }

    override fun destroy() =
        safely("destroy") {
            (webView.parent as? ViewGroup)?.removeView(webView)
            webView.webChromeClient = null
            webView.setDownloadListener(null)
            webView.setOnLongClickListener(null)
            webView.webViewClient = WebViewClient()
            runCatching { webView.stopLoading() }
            runCatching { webView.clearFormData() }
            webView.destroy()
        }

    private inline fun <T> safely(
        operation: String,
        block: () -> T,
    ): T =
        try {
            block()
        } catch (failure: IllegalStateException) {
            throw BrowserEngineException("Unable to $operation WebView.", failure)
        }
}
