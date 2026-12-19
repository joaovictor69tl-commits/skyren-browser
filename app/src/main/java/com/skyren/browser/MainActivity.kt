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

private const val HOME_URL = "https://www.google.com"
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

