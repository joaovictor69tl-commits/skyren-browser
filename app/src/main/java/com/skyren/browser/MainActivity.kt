package com.skyren.browser

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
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
import com.skyren.browser.core.engine.AndroidWebViewEngine
import com.skyren.browser.core.engine.BrowserEngineFactory
import com.skyren.browser.core.search.BrowserInputResolver
import com.skyren.browser.core.search.BrowserInputResult
import com.skyren.browser.core.search.SearchEngine
import com.skyren.browser.core.tabs.BrowserTabManager
import com.skyren.browser.core.tabs.BrowserTabSnapshot
import com.skyren.browser.core.tabs.SharedPreferencesTabSessionStore

private val SkyrenBackground = Color(0xFF101012)
private val SkyrenAccent = Color(0xFFB32635)
private const val HOME_URL = "https://www.google.com"

class MainActivity : ComponentActivity() {
    private lateinit var tabManager: BrowserTabManager
    private var activeEngine by mutableStateOf<AndroidWebViewEngine?>(null)
    private var uiRevision by mutableIntStateOf(0)
    private var currentUrl by mutableStateOf(HOME_URL)
    private var address by mutableStateOf(HOME_URL)
    private var pageTitle by mutableStateOf("Nova aba")
    private var isLoading by mutableStateOf(false)
    private var canGoBack by mutableStateOf(false)
    private var canGoForward by mutableStateOf(false)
    private var errorMessage by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tabManager =
            BrowserTabManager(
                engineFactory =
                    BrowserEngineFactory { tabId ->
                        AndroidWebViewEngine(this, callbacksFor(tabId))
                    },
                sessionStore =
                    SharedPreferencesTabSessionStore(
                        getSharedPreferences("skyren.browser.tabs", MODE_PRIVATE),
                    ),
            )

        val restoredTabs = tabManager.snapshots()
        val initialTab =
            if (restoredTabs.isEmpty()) {
                tabManager.openTab(HOME_URL)
            } else {
                restoredTabs.firstOrNull { it.id == tabManager.activeId() } ?: restoredTabs.first()
            }
        activateTab(initialTab.id)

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
                uiRevision
                SkyrenBrowserScreen(
                    tabs = tabManager.snapshots(),
                    activeTabId = tabManager.activeId(),
                    activeEngine = activeEngine,
                    address = address,
                    pageTitle = pageTitle,
                    isLoading = isLoading,
                    canGoBack = canGoBack,
                    canGoForward = canGoForward,
                    errorMessage = errorMessage,
                    onAddressChange = { address = it },
                    onNavigate = ::navigate,
                    onBack = { activeEngine?.goBack() },
                    onForward = { activeEngine?.goForward() },
                    onReload = ::reloadActiveTab,
                    onNewTab = { openTab() },
                    onSelectTab = ::activateTab,
                    onCloseTab = ::closeTab,
                )
            }
        }
    }

    override fun onDestroy() {
        if (::tabManager.isInitialized) {
            tabManager.releaseEngines()
        }
        super.onDestroy()
    }

    private fun callbacksFor(tabId: String): AndroidWebViewEngine.Callbacks =
        object : AndroidWebViewEngine.Callbacks {
            override fun onPageStarted(url: String) {
                runOnUiThread {
                    if (tabManager.activeId() == tabId) {
                        isLoading = true
                        errorMessage = null
                        currentUrl = url
                        address = url
                        syncNavigationState()
                    }
                }
            }

            override fun onPageFinished(url: String, title: String) {
                runOnUiThread {
                    if (tabManager.snapshots().any { it.id == tabId }) {
                        tabManager.updatePage(tabId, url, title)
                    }
                    if (tabManager.activeId() == tabId) {
                        currentUrl = url
                        address = url
                        pageTitle = title.ifBlank { url }
                        isLoading = false
                        errorMessage = null
                        syncNavigationState()
                    }
                    uiRevision += 1
                }
            }

            override fun onProgress(progress: Int) {
                runOnUiThread {
                    if (tabManager.activeId() == tabId) {
                        isLoading = progress < 100
                    }
                }
            }

            override fun onMainFrameError(message: String) {
                runOnUiThread {
                    if (tabManager.activeId() == tabId) {
                        isLoading = false
                        errorMessage = message
                    }
                }
            }

            override fun onRendererGone() {
                runOnUiThread {
                    if (tabManager.activeId() == tabId) {
                        isLoading = false
                        canGoBack = false
                        canGoForward = false
                        tabManager.forgetRenderer(tabId)
                        activeEngine = null
                        errorMessage =
                            "O mecanismo desta página foi encerrado. Toque em atualizar para restaurar a aba."
                    }
                }
            }
        }

    private fun syncNavigationState() {
        val view = activeEngine?.webView ?: return
        canGoBack = view.canGoBack()
        canGoForward = view.canGoForward()
    }

    private fun navigate(rawInput: String, searchEngine: SearchEngine) {
        when (val result = BrowserInputResolver.resolve(rawInput, searchEngine)) {
            is BrowserInputResult.Navigate -> loadInActiveTab(result.url)
            is BrowserInputResult.Search -> loadInActiveTab(result.url)
            is BrowserInputResult.Invalid -> errorMessage = result.reason
        }
    }

    private fun reloadActiveTab() {
        val tabId = tabManager.activeId() ?: return
        if (activeEngine == null) {
            activateTab(tabId)
        } else {
            activeEngine?.reload()
        }
    }

    private fun loadInActiveTab(url: String) {
        val engine = activeEngine ?: return
        address = url
        currentUrl = url
        errorMessage = null
        try {
            engine.load(url)
        } catch (failure: com.skyren.browser.core.engine.BrowserEngineException) {
            errorMessage = failure.message ?: "Não foi possível abrir esta página."
        }
    }

    private fun openTab() {
        try {
            val tab = tabManager.openTab(HOME_URL)
            activateTab(tab.id)
        } catch (failure: com.skyren.browser.core.engine.BrowserEngineException) {
            errorMessage = failure.message ?: "Não foi possível abrir uma nova aba."
        }
    }

    private fun activateTab(tabId: String) {
        try {
            val engine = tabManager.activate(tabId) as AndroidWebViewEngine
            activeEngine = engine
            val tab = tabManager.snapshots().first { it.id == tabId }
            currentUrl = tab.url
            address = tab.url
            pageTitle = tab.title.ifBlank { "Nova aba" }
            errorMessage = null
            isLoading = false
            syncNavigationState()
            uiRevision += 1
        } catch (failure: com.skyren.browser.core.engine.BrowserEngineException) {
            errorMessage = failure.message ?: "Não foi possível restaurar esta aba."
        }
    }

    private fun closeTab(tabId: String) {
        val wasActive = tabManager.activeId() == tabId
        try {
            tabManager.closeTab(tabId)
            if (tabManager.snapshots().isEmpty()) {
                openTab()
            } else if (wasActive) {
                tabManager.activeId()?.let(::activateTab)
            }
            uiRevision += 1
        } catch (failure: com.skyren.browser.core.engine.BrowserEngineException) {
            errorMessage = failure.message ?: "Não foi possível fechar esta aba."
        }
    }
}

@Suppress("FunctionNaming", "ktlint:standard:function-naming")
@Composable
private fun SkyrenBrowserScreen(
    tabs: List<BrowserTabSnapshot>,
    activeTabId: String?,
    activeEngine: AndroidWebViewEngine?,
    address: String,
    pageTitle: String,
    isLoading: Boolean,
    canGoBack: Boolean,
    canGoForward: Boolean,
    errorMessage: String?,
    onAddressChange: (String) -> Unit,
    onNavigate: (String, SearchEngine) -> Unit,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onReload: () -> Unit,
    onNewTab: () -> Unit,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
) {
    var searchEngine by remember { mutableStateOf(SearchEngine.GOOGLE) }
    var searchMenuExpanded by remember { mutableStateOf(false) }

    BackHandler(enabled = canGoBack) { onBack() }

    Column(
        modifier = Modifier.fillMaxSize().background(SkyrenBackground).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text("SKYREN", style = MaterialTheme.typography.titleLarge, color = Color.White)
            Spacer(modifier = Modifier.weight(1f))
            Box {
                TextButton(onClick = { searchMenuExpanded = true }) {
                    Text(if (searchEngine == SearchEngine.GOOGLE) "Google" else "DuckDuckGo")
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

        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tabs.forEach { tab ->
                val selected = tab.id == activeTabId
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) Color(0xFF382027) else Color(0xFF202024),
                ) {
                    Row(
                        modifier = Modifier.padding(start = 10.dp, end = 2.dp, top = 2.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextButton(onClick = { onSelectTab(tab.id) }) {
                            Text(
                                text = tab.title.ifBlank { tab.url.removePrefix("https://").take(18) },
                                color = if (selected) Color.White else Color(0xFFB9B9C0),
                                maxLines = 1,
                            )
                        }
                        IconButton(onClick = { onCloseTab(tab.id) }) {
                            Icon(Icons.Default.Close, contentDescription = "Fechar aba", tint = Color.LightGray)
                        }
                    }
                }
            }
            IconButton(onClick = onNewTab) {
                Icon(Icons.Default.Add, contentDescription = "Nova aba", tint = Color.White)
            }
        }

        OutlinedTextField(
            value = address,
            onValueChange = onAddressChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(17.dp),
            placeholder = { Text("Pesquisar ou inserir endereço") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
            keyboardActions = KeyboardActions(onGo = { onNavigate(address, searchEngine) }),
        )

        if (errorMessage != null) {
            Text(
                text = errorMessage,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(horizontal = 6.dp),
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            IconButton(enabled = canGoBack, onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
            }
            IconButton(enabled = canGoForward, onClick = onForward) {
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Avançar")
            }
            IconButton(enabled = activeEngine != null, onClick = onReload) {
                Icon(Icons.Default.Refresh, contentDescription = "Atualizar")
            }
            Spacer(modifier = Modifier.weight(1f))
            Button(
                onClick = { onNavigate(address, searchEngine) },
                colors = ButtonDefaults.buttonColors(containerColor = SkyrenAccent),
            ) {
                Text("Ir")
            }
        }

        if (isLoading) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = SkyrenAccent)
        }

        Surface(
            modifier = Modifier.fillMaxWidth().weight(1f),
            shape = RoundedCornerShape(17.dp),
            color = Color.White,
        ) {
            if (activeEngine != null) {
                key(activeTabId) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { activeEngine.webView },
                    )
                }
            }
        }
        Text(
            text = pageTitle,
            color = Color(0xFF85858D),
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
        )
    }
}
