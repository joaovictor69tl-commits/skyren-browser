package com.skyren.browser

import android.annotation.SuppressLint
import android.net.http.SslError
import android.os.Bundle
import android.view.ViewGroup
import android.webkit.RenderProcessGoneDetail
import android.webkit.SslErrorHandler
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.skyren.browser.core.search.BrowserInputResolver
import com.skyren.browser.core.search.BrowserInputResult
import com.skyren.browser.core.search.SearchEngine

private val SkyrenBackground = Color(0xFF101012)
private val SkyrenAccent = Color(0xFFB32635)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme =
                    darkColorScheme(
                        primary = SkyrenAccent,
                        background = SkyrenBackground,
                        surface = Color(0xFF1B1B20),
                        onBackground = Color(0xFFF4F4F5),
                        onSurface = Color(0xFFF4F4F5),
                    ),
            ) {
                SkyrenBrowserScreen()
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Suppress("FunctionNaming", "ktlint:standard:function-naming")
@Composable
private fun SkyrenBrowserScreen() {
    var address by remember { mutableStateOf("https://www.google.com") }
    var currentUrl by remember { mutableStateOf("https://www.google.com") }
    var webView by remember { mutableStateOf<WebView?>(null) }
    var webViewGeneration by remember { mutableIntStateOf(0) }
    var canGoBack by remember { mutableStateOf(false) }
    var canGoForward by remember { mutableStateOf(false) }
    var searchEngine by remember { mutableStateOf(SearchEngine.GOOGLE) }
    var searchMenuExpanded by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(false) }

    fun syncNavigationState(view: WebView) {
        canGoBack = view.canGoBack()
        canGoForward = view.canGoForward()
    }

    fun navigate(rawInput: String) {
        when (val result = BrowserInputResolver.resolve(rawInput, searchEngine)) {
            is BrowserInputResult.Navigate -> {
                address = result.url
                currentUrl = result.url
                errorMessage = null
                webView?.loadUrl(result.url)
            }

            is BrowserInputResult.Search -> {
                address = rawInput.trim()
                currentUrl = result.url
                errorMessage = null
                webView?.loadUrl(result.url)
            }

            is BrowserInputResult.Invalid -> {
                errorMessage = result.reason
            }
        }
    }

    BackHandler(enabled = canGoBack) {
        webView?.goBack()
    }

    DisposableEffect(Unit) {
        onDispose {
            webView?.let { view ->
                view.stopLoading()
                view.webChromeClient = null
                view.webViewClient = WebViewClient()
                (view.parent as? ViewGroup)?.removeView(view)
                view.destroy()
            }
            webView = null
        }
    }

    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .background(SkyrenBackground)
                .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "SKYREN",
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
            )
            Spacer(modifier = Modifier.weight(1f))
            Box {
                TextButton(onClick = { searchMenuExpanded = true }) {
                    Text(
                        if (searchEngine == SearchEngine.GOOGLE) {
                            "Google"
                        } else {
                            "DuckDuckGo"
                        },
                    )
                }
                DropdownMenu(
                    expanded = searchMenuExpanded,
                    onDismissRequest = { searchMenuExpanded = false },
                ) {
                    DropdownMenuItem(
                        text = { Text("Google") },
                        onClick = {
                            searchEngine = SearchEngine.GOOGLE
                            searchMenuExpanded = false
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("DuckDuckGo") },
                        onClick = {
                            searchEngine = SearchEngine.DUCKDUCKGO
                            searchMenuExpanded = false
                        },
                    )
                }
            }
        }

        OutlinedTextField(
            value = address,
            onValueChange = {
                address = it
                errorMessage = null
            },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            placeholder = { Text("Pesquisar ou inserir endereço") },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = null,
                )
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
            keyboardActions = KeyboardActions(onGo = { navigate(address) }),
        )

        errorMessage?.let { message ->
            Text(
                text = message,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(start = 8.dp, top = 4.dp),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                enabled = canGoBack,
                onClick = { webView?.goBack() },
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Voltar",
                )
            }
            IconButton(
                enabled = canGoForward,
                onClick = { webView?.goForward() },
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = "Avançar",
                )
            }
            IconButton(
                enabled = currentUrl.isNotBlank(),
                onClick = { webView?.reload() },
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "Atualizar",
                )
            }
            Spacer(modifier = Modifier.weight(1f))
            Button(
                onClick = { navigate(address) },
                colors = ButtonDefaults.buttonColors(containerColor = SkyrenAccent),
            ) {
                Text("Ir")
            }
        }

        if (isLoading) {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth(),
                color = SkyrenAccent,
            )
        }

        Surface(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .weight(1f),
            shape = RoundedCornerShape(18.dp),
            color = Color.White,
        ) {
            key(webViewGeneration) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { viewContext ->
                        WebView(viewContext).apply {
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.loadsImagesAutomatically = true
                            settings.allowFileAccess = false
                            settings.allowContentAccess = false
                            settings.mixedContentMode =
                                WebSettings.MIXED_CONTENT_NEVER_ALLOW
                            settings.javaScriptCanOpenWindowsAutomatically = false
                            settings.setSupportMultipleWindows(false)
                            settings.safeBrowsingEnabled = true

                            webViewClient =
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
                                        isLoading = true
                                        errorMessage = null
                                        syncNavigationState(view)
                                    }

                                    override fun onPageFinished(
                                        view: WebView,
                                        url: String,
                                    ) {
                                        currentUrl = url
                                        address = url
                                        isLoading = false
                                        syncNavigationState(view)
                                    }

                                    override fun onReceivedSslError(
                                        view: WebView,
                                        handler: SslErrorHandler,
                                        error: SslError,
                                    ) {
                                        handler.cancel()
                                        isLoading = false
                                        errorMessage =
                                            "A conexão segura falhou. O SKYREN bloqueou esta página."
                                    }

                                    override fun onRenderProcessGone(
                                        view: WebView,
                                        detail: RenderProcessGoneDetail,
                                    ): Boolean {
                                        isLoading = false
                                        canGoBack = false
                                        canGoForward = false
                                        errorMessage =
                                            "O mecanismo da página foi reiniciado. Tente carregar novamente."
                                        (view.parent as? ViewGroup)?.removeView(view)
                                        view.stopLoading()
                                        view.destroy()
                                        webView = null
                                        webViewGeneration += 1
                                        return true
                                    }

                                    override fun onReceivedHttpError(
                                        view: WebView,
                                        request: WebResourceRequest,
                                        response: WebResourceResponse,
                                    ) {
                                        if (request.isForMainFrame) {
                                            errorMessage =
                                                "O site respondeu com erro HTTP ${response.statusCode}."
                                        }
                                    }

                                    override fun onReceivedError(
                                        view: WebView,
                                        request: WebResourceRequest,
                                        error: WebResourceError,
                                    ) {
                                        if (request.isForMainFrame) {
                                            isLoading = false
                                            errorMessage =
                                                "Não foi possível carregar esta página. Verifique sua conexão e tente novamente."
                                        }
                                    }
                                }

                            webChromeClient =
                                object : WebChromeClient() {
                                    override fun onProgressChanged(
                                        view: WebView,
                                        newProgress: Int,
                                    ) {
                                        isLoading = newProgress < 100
                                    }
                                }
                            webView = this
                            loadUrl(currentUrl)
                        }
                    },
                    update = { view -> webView = view },
                )
            }
        }
    }
}
