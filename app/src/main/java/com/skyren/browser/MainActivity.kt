package com.skyren.browser

import android.Manifest
import android.app.DownloadManager
import android.content.ActivityNotFoundException
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.database.Cursor
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.view.WindowManager
import android.webkit.CookieManager
import android.webkit.URLUtil
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.webkit.WebViewFeature
import com.skyren.browser.core.data.BrowserDataStore
import com.skyren.browser.core.data.BrowserEntry
import com.skyren.browser.core.data.canSaveBookmark
import com.skyren.browser.core.data.shouldRecordHistory
import com.skyren.browser.core.engine.AndroidIncognitoProfileStore
import com.skyren.browser.core.engine.AndroidWebViewEngine
import com.skyren.browser.core.engine.BrowserEngineFactory
import com.skyren.browser.core.engine.INCOGNITO_UNAVAILABLE_MESSAGE
import com.skyren.browser.core.engine.isIncognitoModeAvailable
import com.skyren.browser.core.search.BrowserInputResolver
import com.skyren.browser.core.search.BrowserInputResult
import com.skyren.browser.core.search.SearchEngine
import com.skyren.browser.core.tabs.BrowserTabManager
import com.skyren.browser.core.tabs.SharedPreferencesTabSessionStore

private const val HOME_URL = "https://www.google.com"

class MainActivity : ComponentActivity() {
    private lateinit var tabManager: BrowserTabManager
    private lateinit var dataStore: BrowserDataStore
    private val incognitoProfileStore = AndroidIncognitoProfileStore()
    private val incognitoAvailable by lazy {
        isIncognitoModeAvailable(WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE))
    }
    private var activeEngine by mutableStateOf<AndroidWebViewEngine?>(null)
    private var uiRevision by mutableIntStateOf(0)
    private var address by mutableStateOf(HOME_URL)
    private var pageTitle by mutableStateOf("Nova aba")
    private var isLoading by mutableStateOf(false)
    private var canGoBack by mutableStateOf(false)
    private var canGoForward by mutableStateOf(false)
    private var errorMessage by mutableStateOf<String?>(null)
    private var downloads by mutableStateOf<List<BrowserDownload>>(emptyList())
    private var pendingDownload: PendingDownload? = null
    private val storagePermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            val request = pendingDownload
            pendingDownload = null
            if (granted && request != null) {
                enqueueDownload(
                    request.url,
                    request.userAgent,
                    request.contentDisposition,
                    request.mimeType,
                    request.isIncognito,
                )
            } else if (request != null) {
                Toast.makeText(this, "Permissão necessária para salvar em Downloads.", Toast.LENGTH_LONG).show()
            }
        }
    private val failedPageLoads = mutableSetOf<String>()
    private var downloadReceiverRegistered = false
    private val downloadReceiver =
        object : BroadcastReceiver() {
            override fun onReceive(
                context: Context?,
                intent: Intent?,
            ) {
                if (::tabManager.isInitialized) refreshDownloads()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        incognitoProfileStore.clearProfile()
        dataStore = BrowserDataStore(getSharedPreferences("skyren.browser.data", MODE_PRIVATE))
        tabManager =
            BrowserTabManager(
                engineFactory =
                    BrowserEngineFactory { tabId, isIncognito ->
                        AndroidWebViewEngine(this, callbacksFor(tabId), isIncognito)
                    },
                sessionStore =
                    SharedPreferencesTabSessionStore(
                        getSharedPreferences("skyren.browser.tabs", MODE_PRIVATE),
                    ),
                incognitoProfileCleaner = incognitoProfileStore,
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
                    incognitoAvailable = incognitoAvailable,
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
                    onRemoveHistory = { url ->
                        dataStore.removeHistory(url)
                        uiRevision += 1
                    },
                    downloads = downloads,
                    onOpenDownloads = ::openDownloads,
                    onOpenDownload = ::openDownloadedFile,
                    onRefreshDownloads = ::refreshDownloads,
                    onCancelDownload = ::cancelDownload,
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

    override fun onStart() {
        super.onStart()
        if (!downloadReceiverRegistered) {
            ContextCompat.registerReceiver(
                this,
                downloadReceiver,
                IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE),
                ContextCompat.RECEIVER_NOT_EXPORTED,
            )
            downloadReceiverRegistered = true
        }
    }

    override fun onStop() {
        if (downloadReceiverRegistered) {
            unregisterReceiver(downloadReceiver)
            downloadReceiverRegistered = false
        }
        super.onStop()
    }

    override fun onDestroy() {
        if (::tabManager.isInitialized) {
            val hasIncognitoTabs = tabManager.snapshots().any { it.isIncognito }
            tabManager.releaseEngines()
            if (hasIncognitoTabs) incognitoProfileStore.clearProfile()
        }
        super.onDestroy()
    }

    private fun callbacksFor(tabId: String): AndroidWebViewEngine.Callbacks =
        object : AndroidWebViewEngine.Callbacks {
            override fun onPageStarted(url: String) {
                runOnUiThread {
                    failedPageLoads.remove(tabId)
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
                    val pageLoadFailed = failedPageLoads.remove(tabId)
                    if (tabManager.snapshots().any { it.id == tabId }) {
                        tabManager.updatePage(tabId, url, title)
                        val isIncognito = tabManager.snapshots().firstOrNull { it.id == tabId }?.isIncognito == true
                        if (shouldRecordHistory(isIncognito) && !pageLoadFailed) {
                            dataStore.addHistory(BrowserEntry(url, title))
                        }
                    }
                    if (tabManager.activeId() == tabId) {
                        address = url
                        pageTitle = title.ifBlank { url }
                        isLoading = false
                        if (!pageLoadFailed) errorMessage = null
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
                    failedPageLoads.add(tabId)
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
        if (isIncognito && !incognitoAvailable) {
            errorMessage = INCOGNITO_UNAVAILABLE_MESSAGE
            return
        }
        if (isIncognito) setIncognitoWindow(true)
        try {
            val tab = tabManager.openTab(HOME_URL, isIncognito)
            activateTab(tab.id)
        } catch (failure: com.skyren.browser.core.engine.BrowserEngineException) {
            updateIncognitoWindow()
            errorMessage = failure.message ?: "Não foi possível abrir uma nova aba."
        }
    }

    private fun activateTab(tabId: String) {
        try {
            val engine = tabManager.activate(tabId) as AndroidWebViewEngine
            activeEngine = engine
            val tab = tabManager.snapshots().first { it.id == tabId }
            updateIncognitoWindow()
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
        val isIncognito = tabManager.snapshots().firstOrNull { it.id == tabManager.activeId() }?.isIncognito == true
        if (canSaveBookmark(isIncognito) &&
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
        if (!isSupportedDownloadUrl(url)) {
            Toast
                .makeText(
                    this,
                    "Downloads de conteúdo blob/data ainda não são suportados por este navegador.",
                    Toast.LENGTH_LONG,
                ).show()
            return
        }
        if (requestLegacyDownloadPermission(url, userAgent, contentDisposition, mimeType, isIncognito)) return
        try {
            val fileName = downloadFileName(url, contentDisposition, mimeType)
            val request = createDownloadRequest(url, userAgent, mimeType, fileName, isIncognito)
            val manager = getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            manager.enqueue(request)
            showDownloadStarted(fileName, isIncognito)
        } catch (_: Exception) {
            Toast.makeText(this, "Não foi possível iniciar o download.", Toast.LENGTH_LONG).show()
        }
    }

    private fun isSupportedDownloadUrl(url: String): Boolean = url.startsWith("https://") || url.startsWith("http://")

    private fun requestLegacyDownloadPermission(
        url: String,
        userAgent: String,
        contentDisposition: String?,
        mimeType: String?,
        isIncognito: Boolean,
    ): Boolean {
        if (Build.VERSION.SDK_INT > Build.VERSION_CODES.P ||
            ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_EXTERNAL_STORAGE) ==
            PackageManager.PERMISSION_GRANTED
        ) {
            return false
        }
        pendingDownload = PendingDownload(url, userAgent, contentDisposition, mimeType, isIncognito)
        storagePermissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        return true
    }

    private fun downloadFileName(
        url: String,
        contentDisposition: String?,
        mimeType: String?,
    ): String =
        URLUtil
            .guessFileName(url, contentDisposition, mimeType)
            .substringAfterLast('/')
            .replace(Regex("[\\\\/:*?<>|]"), "_")
            .trim()
            .takeIf { it.isNotBlank() && it != "." && it != ".." }
            ?: "download"

    private fun createDownloadRequest(
        url: String,
        userAgent: String,
        mimeType: String?,
        fileName: String,
        isIncognito: Boolean,
    ): DownloadManager.Request =
        DownloadManager.Request(url.toUri()).apply {
            setTitle(fileName)
            setDescription("Baixando pelo SKYREN")
            setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
            setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            setAllowedOverMetered(true)
            setAllowedOverRoaming(false)
            if (!mimeType.isNullOrBlank()) setMimeType(mimeType)
            if (!isIncognito) {
                CookieManager.getInstance().getCookie(url)?.let { addRequestHeader("Cookie", it) }
            }
            if (userAgent.isNotBlank()) addRequestHeader("User-Agent", userAgent)
        }

    private fun showDownloadStarted(
        fileName: String,
        isIncognito: Boolean,
    ) {
        val message =
            if (isIncognito) {
                "Download anônimo iniciado. O arquivo ficará na pasta Downloads e o Android exibirá uma notificação."
            } else {
                "Download iniciado: $fileName"
            }
        Toast.makeText(this, message, if (isIncognito) Toast.LENGTH_LONG else Toast.LENGTH_SHORT).show()
    }

    private fun openDownloads() = refreshDownloads()

    private fun cancelDownload(downloadId: Long) {
        val manager = getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        if (manager.remove(downloadId) > 0) {
            Toast.makeText(this, "Download cancelado.", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(this, "Não foi possível cancelar este download.", Toast.LENGTH_SHORT).show()
        }
        refreshDownloads()
    }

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
        val reason = getInt(getColumnIndexOrThrow(DownloadManager.COLUMN_REASON))
        return BrowserDownload(id, title, status, downloaded, total, reason)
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

    private fun updateIncognitoWindow() {
        setIncognitoWindow(tabManager.snapshots().any { it.isIncognito })
    }

    private fun setIncognitoWindow(isIncognito: Boolean) {
        if (isIncognito) {
            window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    private fun closeTab(tabId: String) {
        failedPageLoads.remove(tabId)
        updateIncognitoWindow()
        val wasActive = tabManager.activeId() == tabId
        try {
            tabManager.closeTab(tabId)
            updateIncognitoWindow()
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

private data class PendingDownload(
    val url: String,
    val userAgent: String,
    val contentDisposition: String?,
    val mimeType: String?,
    val isIncognito: Boolean,
)
