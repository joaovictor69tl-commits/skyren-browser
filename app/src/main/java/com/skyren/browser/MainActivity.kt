package com.skyren.browser

import android.app.DownloadManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.database.Cursor
import android.os.Bundle
import android.os.Environment
import android.view.WindowManager
import android.webkit.CookieManager
import android.webkit.URLUtil
import android.widget.Toast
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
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
import androidx.core.net.toUri
import androidx.webkit.ProfileStore
import androidx.webkit.WebViewFeature
import com.skyren.browser.core.data.BrowserDataStore
import com.skyren.browser.core.data.BrowserEntry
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
private const val DOWNLOAD_PROGRESS_COMPLETE = 100
private const val MAX_VISIBLE_LIST_ITEMS = 30
private val DOWNLOAD_DIALOG_MAX_HEIGHT = 360.dp
private val DOWNLOAD_ITEM_SPACING = 8.dp
private const val INCOGNITO_PROFILE_PREFIX = "skyren_incognito_"

class MainActivity : ComponentActivity() {
    private lateinit var tabManager: BrowserTabManager
    private lateinit var dataStore: BrowserDataStore
    private var activeEngine by mutableStateOf<AndroidWebViewEngine?>(null)
    private var uiRevision by mutableIntStateOf(0)
    private var address by mutableStateOf(HOME_URL)
    private var pageTitle by mutableStateOf("Nova aba")
    private var isLoading by mutableStateOf(false)
    private var canGoBack by mutableStateOf(false)
    private var canGoForward by mutableStateOf(false)
    private var errorMessage by mutableStateOf<String?>(null)
    private var downloads by mutableStateOf<List<BrowserDownload>>(emptyList())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        clearStaleIncognitoProfiles()
        dataStore = BrowserDataStore(getSharedPreferences("skyren.browser.data", MODE_PRIVATE))
        tabManager =
            BrowserTabManager(
                engineFactory =
                    BrowserEngineFactory { tabId, isIncognito ->
                        AndroidWebViewEngine(this, callbacksFor(tabId), isIncognito, tabId)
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
                val currentTabs = remember(uiRevision) { tabManager.snapshots() }
                SkyrenBrowserScreen(
                    tabs = currentTabs,
                    activeTabId = tabManager.activeId(),
                    activeEngine = activeEngine,
                    address = address,
                    pageTitle = pageTitle,
                    isLoading = isLoading,
                    canGoBack = canGoBack,
                    canGoForward = canGoForward,
                    errorMessage = errorMessage,
                    bookmarks = dataStore.bookmarks(),
                    history = dataStore.history(),
                    isBookmarked = dataStore.isBookmarked(address),
                    onToggleBookmark = ::toggleBookmark,
                    onRemoveBookmark = ::removeBookmark,
                    downloads = downloads,
                    onOpenDownloads = ::openDownloads,
                    onOpenDownload = ::openDownloadedFile,
                    onRefreshDownloads = ::refreshDownloads,
                    onOpenSavedEntry = { loadInActiveTab(it.url) },
                    onClearHistory = {
                        dataStore.clearHistory()
                        uiRevision += 1
                    },
                    onAddressChange = { address = it },
                    onNavigate = ::navigate,
                    onBack = { activeEngine?.goBack() },
                    onForward = { activeEngine?.goForward() },
                    onReload = ::reloadActiveTab,
                    onNewTab = { openTab() },
                    onNewIncognitoTab = { openTab(isIncognito = true) },
                    onSelectTab = ::activateTab,
                    onCloseTab = ::closeTab,
                )
            }
        }
    }

    override fun onDestroy() {
        if (::tabManager.isInitialized) {
            val privateTabIds = tabManager.snapshots().filter { it.isIncognito }.map { it.id }
            tabManager.releaseEngines()
            privateTabIds.forEach(::clearIncognitoProfile)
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
                        address = url
                        syncNavigationState()
                    }
                }
            }

            override fun onPageFinished(
                url: String,
                title: String,
            ) {
                runOnUiThread {
                    if (tabManager.snapshots().any { it.id == tabId }) {
                        tabManager.updatePage(tabId, url, title)
                        if (tabManager.snapshots().firstOrNull { it.id == tabId }?.isIncognito != true) {
                            dataStore.addHistory(BrowserEntry(url, title))
                        }
                    }
                    if (tabManager.activeId() == tabId) {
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

            override fun onDownloadRequested(
                url: String,
                userAgent: String,
                contentDisposition: String?,
                mimeType: String?,
            ) {
                runOnUiThread {
                    val privateTab = tabManager.snapshots().firstOrNull { it.id == tabId }?.isIncognito == true
                    enqueueDownload(url, userAgent, contentDisposition, mimeType, privateTab)
                }
            }

            override fun onRendererGone() {
                runOnUiThread {
                    tabManager.forgetRenderer(tabId)
                    if (tabManager.activeId() == tabId) {
                        isLoading = false
                        canGoBack = false
                        canGoForward = false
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

    private fun navigate(
        rawInput: String,
        searchEngine: SearchEngine,
    ) {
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
        errorMessage = null
        try {
            engine.load(url)
        } catch (failure: com.skyren.browser.core.engine.BrowserEngineException) {
            errorMessage = failure.message ?: "Não foi possível abrir esta página."
        }
    }

    private fun openTab(isIncognito: Boolean = false) {
        try {
            val tab = tabManager.openTab(HOME_URL, isIncognito)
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
            setIncognitoWindow(tab.isIncognito)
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

    private fun removeBookmark(url: String) {
        dataStore.toggleBookmark(BrowserEntry(url, ""))
        uiRevision += 1
    }

    private fun toggleBookmark() {
        if (tabManager.snapshots().firstOrNull { it.id == tabManager.activeId() }?.isIncognito != true &&
            (address.startsWith("http://") || address.startsWith("https://"))
        ) {
            dataStore.toggleBookmark(BrowserEntry(address, pageTitle))
            uiRevision += 1
        }
    }

    private fun enqueueDownload(
        url: String,
        userAgent: String,
        contentDisposition: String?,
        mimeType: String?,
        isIncognito: Boolean,
    ) {
        try {
            val fileName =
                URLUtil
                    .guessFileName(url, contentDisposition, mimeType)
                    .substringAfterLast('/')
                    .replace(Regex("[\\\\/:*?<>|]"), "_")
                    .ifBlank { "download" }
            val request =
                DownloadManager.Request(url.toUri()).apply {
                    setTitle(fileName)
                    setDescription("Baixando pelo SKYREN")
                    setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
                    setNotificationVisibility(
                        DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED,
                    )
                    setAllowedOverMetered(true)
                    setAllowedOverRoaming(false)
                    if (!mimeType.isNullOrBlank()) setMimeType(mimeType)
                    if (!isIncognito) {
                        CookieManager.getInstance().getCookie(url)?.let { addRequestHeader("Cookie", it) }
                    }
                    if (userAgent.isNotBlank()) addRequestHeader("User-Agent", userAgent)
                }
            val manager = getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            manager.enqueue(request)
            Toast.makeText(this, "Download iniciado: $fileName", Toast.LENGTH_SHORT).show()
        } catch (_: Exception) {
            Toast.makeText(this, "Não foi possível iniciar o download.", Toast.LENGTH_LONG).show()
        }
    }

    private fun openDownloads() = refreshDownloads()

    private fun refreshDownloads() {
        val manager = getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        downloads = manager.query(DownloadManager.Query()).use(::readDownloads)
        uiRevision += 1
    }

    private fun readDownloads(cursor: Cursor): List<BrowserDownload> {
        val items = mutableListOf<BrowserDownload>()
        while (cursor.moveToNext()) items += cursor.toBrowserDownload()
        return items
    }

    private fun Cursor.toBrowserDownload(): BrowserDownload {
        val id = getLong(getColumnIndexOrThrow(DownloadManager.COLUMN_ID))
        val title = getString(getColumnIndexOrThrow(DownloadManager.COLUMN_TITLE)).orEmpty()
        val status = getInt(getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
        val downloaded = getLong(getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR))
        val total = getLong(getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES))
        return BrowserDownload(id, title, status, downloaded, total)
    }

    private fun openDownloadedFile(downloadId: Long) {
        val manager = getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        val uri = manager.getUriForDownloadedFile(downloadId) ?: return
        val mimeType = manager.getMimeTypeForDownloadedFile(downloadId) ?: "*/*"
        val intent =
            Intent(Intent.ACTION_VIEW, uri).apply {
                setDataAndType(uri, mimeType)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        try {
            startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(this, "Não há aplicativo para abrir este arquivo.", Toast.LENGTH_LONG).show()
        }
    }

    private fun clearIncognitoProfile(tabId: String) {
        if (!WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE)) return
        ProfileStore.getInstance().deleteProfile(INCOGNITO_PROFILE_PREFIX + tabId)
    }

    private fun clearStaleIncognitoProfiles() {
        if (!WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE)) return
        val store = ProfileStore.getInstance()
        store
            .getAllProfileNames()
            .filter { it.startsWith(INCOGNITO_PROFILE_PREFIX) }
            .forEach(store::deleteProfile)
    }

    private fun setIncognitoWindow(isIncognito: Boolean) {
        if (isIncognito) {
            window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    private fun closeTab(tabId: String) {
        val closingTab = tabManager.snapshots().firstOrNull { it.id == tabId }
        val wasActive = tabManager.activeId() == tabId
        try {
            tabManager.closeTab(tabId)
            if (closingTab?.isIncognito == true) clearIncognitoProfile(tabId)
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
    downloads: List<BrowserDownload>,
    bookmarks: List<BrowserEntry>,
    history: List<BrowserEntry>,
    isBookmarked: Boolean,
    onToggleBookmark: () -> Unit,
    onRemoveBookmark: (String) -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenDownload: (Long) -> Unit,
    onRefreshDownloads: () -> Unit,
    onOpenSavedEntry: (BrowserEntry) -> Unit,
    onClearHistory: () -> Unit,
    onAddressChange: (String) -> Unit,
    onNavigate: (String, SearchEngine) -> Unit,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onReload: () -> Unit,
    onNewTab: () -> Unit,
    onNewIncognitoTab: () -> Unit,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
) {
    var searchEngine by remember { mutableStateOf(SearchEngine.GOOGLE) }
    var searchMenuExpanded by remember { mutableStateOf(false) }
    var browserMenuExpanded by remember { mutableStateOf(false) }
    var savedList by remember { mutableStateOf<String?>(null) }
    var showDownloads by remember { mutableStateOf(false) }
    val activeTabIsIncognito = tabs.firstOrNull { it.id == activeTabId }?.isIncognito == true

    BackHandler(enabled = canGoBack) { onBack() }

    Column(
        modifier = Modifier.fillMaxSize().background(SkyrenBackground).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text("SKYREN", style = MaterialTheme.typography.titleLarge, color = Color.White)
            Spacer(modifier = Modifier.weight(1f))
            IconButton(onClick = { browserMenuExpanded = true }) {
                Icon(Icons.Default.MoreVert, contentDescription = "Menu do navegador")
            }
            DropdownMenu(
                expanded = browserMenuExpanded,
                onDismissRequest = { browserMenuExpanded = false },
            ) {
                DropdownMenuItem(
                    text = {
                        Text(
                            if (activeTabIsIncognito) {
                                "Favoritos indisponíveis no modo anônimo"
                            } else if (isBookmarked) {
                                "Remover favorito"
                            } else {
                                "Salvar favorito"
                            },
                        )
                    },
                    enabled = !activeTabIsIncognito,
                    onClick = {
                        onToggleBookmark()
                        browserMenuExpanded = false
                    },
                )
                DropdownMenuItem(
                    text = { Text("Nova aba anônima") },
                    onClick = {
                        onNewIncognitoTab()
                        browserMenuExpanded = false
                    },
                )
                DropdownMenuItem(
                    text = { Text("Favoritos") },
                    onClick = {
                        savedList = "Favoritos"
                        browserMenuExpanded = false
                    },
                )
                DropdownMenuItem(
                    text = { Text("Downloads") },
                    leadingIcon = { Icon(Icons.Default.Download, contentDescription = null) },
                    onClick = {
                        onOpenDownloads()
                        showDownloads = true
                        browserMenuExpanded = false
                    },
                )
                DropdownMenuItem(
                    text = { Text("Histórico") },
                    onClick = {
                        savedList = "Histórico"
                        browserMenuExpanded = false
                    },
                )
                DropdownMenuItem(
                    text = { Text("Limpar histórico") },
                    onClick = {
                        onClearHistory()
                        browserMenuExpanded = false
                    },
                )
            }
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
                    color =
                        if (tab.isIncognito) {
                            Color(0xFF34232B)
                        } else if (selected) {
                            Color(0xFF382027)
                        } else {
                            Color(0xFF202024)
                        },
                ) {
                    Row(
                        modifier = Modifier.padding(start = 10.dp, end = 2.dp, top = 2.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextButton(onClick = { onSelectTab(tab.id) }) {
                            Text(
                                text =
                                    (if (tab.isIncognito) "◉ " else "") +
                                        tab.title.ifBlank {
                                            tab.url
                                                .removePrefix(
                                                    "https://",
                                                ).take(18)
                                        },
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
            IconButton(enabled = activeTabId != null, onClick = onReload) {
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
        if (showDownloads) {
            DownloadListDialog(downloads, { showDownloads = false }, onOpenDownload, onRefreshDownloads)
        }
        if (savedList != null) {
            SavedEntriesDialog(
                title = savedList.orEmpty(),
                entries = if (savedList == "Favoritos") bookmarks else history,
                isBookmarks = savedList == "Favoritos",
                onDismiss = { savedList = null },
                onOpenEntry = {
                    onOpenSavedEntry(it)
                    savedList = null
                },
                onRemoveBookmark = onRemoveBookmark,
            )
        }
        Text(
            text = pageTitle,
            color = Color(0xFF85858D),
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
        )
    }
}

private data class BrowserDownload(
    val id: Long,
    val title: String,
    val status: Int,
    val downloadedBytes: Long,
    val totalBytes: Long,
) {
    val progress: Int
        get() = if (totalBytes > 0) ((downloadedBytes * DOWNLOAD_PROGRESS_COMPLETE) / totalBytes).toInt() else 0

    val statusLabel: String
        get() =
            when (status) {
                DownloadManager.STATUS_SUCCESSFUL -> "Concluído"
                DownloadManager.STATUS_FAILED -> "Falhou"
                DownloadManager.STATUS_PAUSED -> "Pausado"
                else -> "Baixando"
            }
}

@Composable
private fun DownloadListDialog(
    downloads: List<BrowserDownload>,
    onDismiss: () -> Unit,
    onOpenDownload: (Long) -> Unit,
    onRefresh: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Downloads") },
        text = {
            Column(
                modifier = Modifier.heightIn(max = DOWNLOAD_DIALOG_MAX_HEIGHT).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(DOWNLOAD_ITEM_SPACING),
            ) {
                if (downloads.isEmpty()) Text("Nenhum download encontrado.")
                downloads.take(MAX_VISIBLE_LIST_ITEMS).forEach { item ->
                    Column {
                        TextButton(
                            onClick = { onOpenDownload(item.id) },
                            enabled = item.status == DownloadManager.STATUS_SUCCESSFUL,
                        ) { Text(item.title.ifBlank { "Arquivo" }, maxLines = 1) }
                        Text(
                            text = "${item.statusLabel} · ${item.progress}%",
                            style = MaterialTheme.typography.labelSmall,
                        )
                        if (item.status == DownloadManager.STATUS_RUNNING) {
                            LinearProgressIndicator(
                                progress = { item.progress / DOWNLOAD_PROGRESS_COMPLETE.toFloat() },
                            )
                        }
                        HorizontalDivider()
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Fechar") } },
        dismissButton = { TextButton(onClick = onRefresh) { Text("Atualizar") } },
    )
}

@Composable
private fun SavedEntriesDialog(
    title: String,
    entries: List<BrowserEntry>,
    isBookmarks: Boolean,
    onDismiss: () -> Unit,
    onOpenEntry: (BrowserEntry) -> Unit,
    onRemoveBookmark: (String) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (entries.isEmpty()) {
                    Text(if (isBookmarks) "Nenhum favorito salvo." else "Histórico vazio.")
                } else {
                    entries.take(MAX_VISIBLE_LIST_ITEMS).forEach { entry ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TextButton(
                                modifier = Modifier.weight(1f),
                                onClick = { onOpenEntry(entry) },
                            ) {
                                Column {
                                    Text(entry.title.ifBlank { entry.url }, maxLines = 1)
                                    Text(entry.url, maxLines = 1, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            if (isBookmarks) {
                                IconButton(onClick = { onRemoveBookmark(entry.url) }) {
                                    Icon(
                                        Icons.Default.DeleteOutline,
                                        contentDescription = "Remover favorito",
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Fechar") }
        },
    )
}
