package com.skyren.browser

import android.app.DownloadManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.skyren.browser.core.data.BrowserEntry
import com.skyren.browser.core.engine.AndroidWebViewEngine
import com.skyren.browser.core.search.SearchEngine
import com.skyren.browser.core.tabs.BrowserTabSnapshot

internal val SkyrenBackground = Color(0xFF101012)
internal val SkyrenAccent = Color(0xFFB32635)
private const val DOWNLOAD_PROGRESS_COMPLETE = 100
private const val MAX_VISIBLE_LIST_ITEMS = 30
private val DOWNLOAD_DIALOG_MAX_HEIGHT = 360.dp
private val DOWNLOAD_ITEM_SPACING = 8.dp

@Composable
internal fun SkyrenBrowserScreen(
    tabs: List<BrowserTabSnapshot>,
    activeTabId: String?,
    incognitoAvailable: Boolean,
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
    onRemoveHistory: (String) -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenDownload: (Long) -> Unit,
    onRefreshDownloads: () -> Unit,
    onCancelDownload: (Long) -> Unit,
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
    var showIncognitoInfo by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }

    BackHandler(enabled = canGoBack) { onBack() }
    Column(
        modifier = Modifier.fillMaxSize().background(SkyrenBackground).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        BrowserHeader(
            activeTabIsIncognito = tabs.firstOrNull { it.id == activeTabId }?.isIncognito == true,
            incognitoAvailable = incognitoAvailable,
            isBookmarked = isBookmarked,
            searchEngine = searchEngine,
            searchMenuExpanded = searchMenuExpanded,
            browserMenuExpanded = browserMenuExpanded,
            onSearchMenuExpandedChange = { searchMenuExpanded = it },
            onBrowserMenuExpandedChange = { browserMenuExpanded = it },
            onSearchEngineChange = { searchEngine = it },
            onToggleBookmark = onToggleBookmark,
            onNewIncognitoTab = {
                onNewIncognitoTab()
                showIncognitoInfo = true
            },
            onShowBookmarks = { savedList = "Favoritos" },
            onShowDownloads = {
                onOpenDownloads()
                showDownloads = true
            },
            onShowHistory = { savedList = "Histórico" },
            onClearHistory = onClearHistory,
            onShowSettings = { showSettings = true },
        )
        BrowserTabStrip(tabs, activeTabId, onSelectTab, onCloseTab, onNewTab)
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
        BrowserErrorMessage(errorMessage)
        BrowserNavigationControls(
            canGoBack,
            canGoForward,
            activeTabId != null,
            onBack,
            onForward,
            onReload,
            { onNavigate(address, searchEngine) },
        )
        BrowserLoadingIndicator(isLoading)
        BrowserWebView(activeEngine, activeTabId)
        if (showIncognitoInfo) {
            IncognitoPrivacyDialog(onDismiss = { showIncognitoInfo = false })
        }
        if (showSettings) {
            BrowserSettingsDialog(
                searchEngine = searchEngine,
                onSearchEngineChange = { searchEngine = it },
                onClearHistory = onClearHistory,
                onDismiss = { showSettings = false },
            )
        }
        BrowserDialogs(
            showDownloads,
            downloads,
            { showDownloads = false },
            onOpenDownload,
            onRefreshDownloads,
            onCancelDownload,
            savedList,
            bookmarks,
            history,
            { savedList = null },
            {
                onOpenSavedEntry(it)
                savedList = null
            },
            onRemoveBookmark,
            onRemoveHistory,
        )
        Text(
            text = pageTitle,
            color = Color(0xFF85858D),
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
        )
    }
}

@Composable
private fun BrowserHeader(
    activeTabIsIncognito: Boolean,
    incognitoAvailable: Boolean,
    isBookmarked: Boolean,
    searchEngine: SearchEngine,
    searchMenuExpanded: Boolean,
    browserMenuExpanded: Boolean,
    onSearchMenuExpandedChange: (Boolean) -> Unit,
    onBrowserMenuExpandedChange: (Boolean) -> Unit,
    onSearchEngineChange: (SearchEngine) -> Unit,
    onToggleBookmark: () -> Unit,
    onNewIncognitoTab: () -> Unit,
    onShowBookmarks: () -> Unit,
    onShowDownloads: () -> Unit,
    onShowHistory: () -> Unit,
    onClearHistory: () -> Unit,
    onShowSettings: () -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text("SKYREN", style = MaterialTheme.typography.titleLarge, color = Color.White)
        Spacer(modifier = Modifier.weight(1f))
        IconButton(onClick = { onBrowserMenuExpandedChange(true) }) {
            Icon(Icons.Default.MoreVert, contentDescription = "Menu do navegador")
        }
        DropdownMenu(
            expanded = browserMenuExpanded,
            onDismissRequest = { onBrowserMenuExpandedChange(false) },
        ) {
            DropdownMenuItem(
                text = {
                    Text(
                        when {
                            activeTabIsIncognito -> "Favoritos indisponíveis no modo anônimo"
                            isBookmarked -> "Remover favorito"
                            else -> "Salvar favorito"
                        },
                    )
                },
                enabled = !activeTabIsIncognito,
                onClick = {
                    onToggleBookmark()
                    onBrowserMenuExpandedChange(false)
                },
            )
            DropdownMenuItem(
                text = {
                    Text(
                        if (incognitoAvailable) {
                            "Nova aba anônima"
                        } else {
                            "Modo anônimo indisponível neste dispositivo"
                        },
                    )
                },
                enabled = incognitoAvailable,
                onClick = {
                    onNewIncognitoTab()
                    onBrowserMenuExpandedChange(false)
                },
            )
            DropdownMenuItem(
                text = { Text("Favoritos") },
                onClick = {
                    onShowBookmarks()
                    onBrowserMenuExpandedChange(false)
                },
            )
            DropdownMenuItem(
                text = { Text("Downloads") },
                leadingIcon = { Icon(Icons.Default.Download, contentDescription = null) },
                onClick = {
                    onShowDownloads()
                    onBrowserMenuExpandedChange(false)
                },
            )
            DropdownMenuItem(
                text = { Text("Histórico") },
                onClick = {
                    onShowHistory()
                    onBrowserMenuExpandedChange(false)
                },
            )
            DropdownMenuItem(
                text = { Text("Limpar histórico") },
                onClick = {
                    onClearHistory()
                    onBrowserMenuExpandedChange(false)
                },
            )
            HorizontalDivider()
            DropdownMenuItem(
                text = { Text("Configurações") },
                onClick = {
                    onShowSettings()
                    onBrowserMenuExpandedChange(false)
                },
            )
        }
        Box {
            TextButton(onClick = { onSearchMenuExpandedChange(true) }) {
                Text(if (searchEngine == SearchEngine.GOOGLE) "Google" else "DuckDuckGo")
            }
            DropdownMenu(
                expanded = searchMenuExpanded,
                onDismissRequest = { onSearchMenuExpandedChange(false) },
            ) {
                DropdownMenuItem(
                    text = { Text("Google") },
                    onClick = {
                        onSearchEngineChange(SearchEngine.GOOGLE)
                        onSearchMenuExpandedChange(false)
                    },
                )
                DropdownMenuItem(
                    text = { Text("DuckDuckGo") },
                    onClick = {
                        onSearchEngineChange(SearchEngine.DUCKDUCKGO)
                        onSearchMenuExpandedChange(false)
                    },
                )
            }
        }
    }
}

@Composable
private fun BrowserTabStrip(
    tabs: List<BrowserTabSnapshot>,
    activeTabId: String?,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onNewTab: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        tabs.forEach { tab ->
            val selected = tab.id == activeTabId
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = tabSurfaceColor(tab.isIncognito, selected),
            ) {
                Row(
                    modifier = Modifier.padding(start = 10.dp, end = 2.dp, top = 2.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = { onSelectTab(tab.id) }) {
                        Text(
                            text = tabDisplayTitle(tab),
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
}

private fun tabSurfaceColor(
    isIncognito: Boolean,
    selected: Boolean,
): Color =
    when {
        isIncognito -> Color(0xFF34232B)
        selected -> Color(0xFF382027)
        else -> Color(0xFF202024)
    }

private fun tabDisplayTitle(tab: BrowserTabSnapshot): String {
    val title = tab.title.ifBlank { tab.url.removePrefix("https://").take(18) }
    return (if (tab.isIncognito) "◉ " else "") + title
}

@Composable
private fun BrowserErrorMessage(errorMessage: String?) {
    if (errorMessage != null) {
        Text(
            text = errorMessage,
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(horizontal = 6.dp),
        )
    }
}

@Composable
private fun BrowserNavigationControls(
    canGoBack: Boolean,
    canGoForward: Boolean,
    canReload: Boolean,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onReload: () -> Unit,
    onNavigate: () -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        IconButton(enabled = canGoBack, onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
        }
        IconButton(enabled = canGoForward, onClick = onForward) {
            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Avançar")
        }
        IconButton(enabled = canReload, onClick = onReload) {
            Icon(Icons.Default.Refresh, contentDescription = "Atualizar")
        }
        Spacer(modifier = Modifier.weight(1f))
        Button(
            onClick = onNavigate,
            colors = ButtonDefaults.buttonColors(containerColor = SkyrenAccent),
        ) {
            Text("Ir")
        }
    }
}

@Composable
private fun BrowserLoadingIndicator(isLoading: Boolean) {
    if (isLoading) {
        LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = SkyrenAccent)
    }
}

@Composable
private fun ColumnScope.BrowserWebView(
    activeEngine: AndroidWebViewEngine?,
    activeTabId: String?,
) {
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
}

@Composable
private fun BrowserSettingsDialog(
    searchEngine: SearchEngine,
    onSearchEngineChange: (SearchEngine) -> Unit,
    onClearHistory: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Configurações") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("Mecanismo de pesquisa", style = MaterialTheme.typography.titleSmall)
                Text(
                    "Escolha onde suas pesquisas serão feitas por padrão.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFAAAAAF),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TextButton(onClick = { onSearchEngineChange(SearchEngine.GOOGLE) }) {
                        Text(
                            if (searchEngine == SearchEngine.GOOGLE) "✓ Google" else "Google",
                            color = if (searchEngine == SearchEngine.GOOGLE) SkyrenAccent else Color.White,
                        )
                    }
                    TextButton(onClick = { onSearchEngineChange(SearchEngine.DUCKDUCKGO) }) {
                        Text(
                            if (searchEngine == SearchEngine.DUCKDUCKGO) "✓ DuckDuckGo" else "DuckDuckGo",
                            color = if (searchEngine == SearchEngine.DUCKDUCKGO) SkyrenAccent else Color.White,
                        )
                    }
                }
                HorizontalDivider()
                Text("Privacidade", style = MaterialTheme.typography.titleSmall)
                Text(
                    "As abas anônimas não são adicionadas ao histórico do SKYREN. " +
                        "Downloads feitos nelas continuam salvos no dispositivo.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFAAAAAF),
                )
                TextButton(onClick = onClearHistory) {
                    Text("Limpar histórico", color = SkyrenAccent)
                }
                HorizontalDivider()
                Text("SKYREN Browser", style = MaterialTheme.typography.titleSmall)
                Text(
                    "Navegador Android • versão inicial",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFAAAAAF),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Concluir") }
        },
    )
}

@Composable
private fun IncognitoPrivacyDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Limites do modo anônimo") },
        text = {
            Text(
                "O modo anônimo não oculta sua atividade da operadora, da rede Wi-Fi ou dos sites que você visita. " +
                    "Arquivos baixados continuam na pasta Downloads e podem gerar notificações do sistema.",
            )
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Entendi") }
        },
    )
}

@Composable
private fun BrowserDialogs(
    showDownloads: Boolean,
    downloads: List<BrowserDownload>,
    onDismissDownloads: () -> Unit,
    onOpenDownload: (Long) -> Unit,
    onRefreshDownloads: () -> Unit,
    onCancelDownload: (Long) -> Unit,
    savedList: String?,
    bookmarks: List<BrowserEntry>,
    history: List<BrowserEntry>,
    onDismissSavedList: () -> Unit,
    onOpenSavedEntry: (BrowserEntry) -> Unit,
    onRemoveBookmark: (String) -> Unit,
    onRemoveHistory: (String) -> Unit,
) {
    if (showDownloads) {
        DownloadListDialog(downloads, onDismissDownloads, onOpenDownload, onRefreshDownloads, onCancelDownload)
    }
    if (savedList != null) {
        SavedEntriesDialog(
            title = savedList,
            entries = if (savedList == "Favoritos") bookmarks else history,
            isBookmarks = savedList == "Favoritos",
            onDismiss = onDismissSavedList,
            onOpenEntry = onOpenSavedEntry,
            onRemoveBookmark = onRemoveBookmark,
            onRemoveHistory = onRemoveHistory,
        )
    }
}

internal fun downloadStatusLabel(
    status: Int,
    reason: Int,
): String =
    when (status) {
        DownloadManager.STATUS_SUCCESSFUL -> "Concluído"
        DownloadManager.STATUS_FAILED -> "Falhou: ${downloadFailureReason(reason)}"
        DownloadManager.STATUS_PAUSED -> "Pausado: ${downloadPauseReason(reason)}"
        DownloadManager.STATUS_PENDING -> "Na fila"
        else -> "Baixando"
    }

private fun downloadFailureReason(reason: Int): String =
    when (reason) {
        DownloadManager.ERROR_FILE_ERROR -> "erro ao gravar arquivo"
        DownloadManager.ERROR_UNHANDLED_HTTP_CODE -> "resposta HTTP não aceita"
        DownloadManager.ERROR_HTTP_DATA_ERROR -> "erro ao receber dados"
        DownloadManager.ERROR_TOO_MANY_REDIRECTS -> "redirecionamentos demais"
        DownloadManager.ERROR_INSUFFICIENT_SPACE -> "espaço insuficiente"
        DownloadManager.ERROR_DEVICE_NOT_FOUND -> "armazenamento indisponível"
        DownloadManager.ERROR_CANNOT_RESUME -> "não foi possível retomar"
        else -> "erro desconhecido ($reason)"
    }

private fun downloadPauseReason(reason: Int): String =
    when (reason) {
        DownloadManager.PAUSED_WAITING_TO_RETRY -> "tentando novamente"
        DownloadManager.PAUSED_WAITING_FOR_NETWORK -> "aguardando rede"
        DownloadManager.PAUSED_QUEUED_FOR_WIFI -> "aguardando Wi-Fi"
        else -> "pausado"
    }

internal data class BrowserDownload(
    val id: Long,
    val title: String,
    val status: Int,
    val downloadedBytes: Long,
    val totalBytes: Long,
    val reason: Int = 0,
) {
    val progress: Int
        get() = if (totalBytes > 0) ((downloadedBytes * DOWNLOAD_PROGRESS_COMPLETE) / totalBytes).toInt() else 0

    val statusLabel: String
        get() = downloadStatusLabel(status, reason)

    val canCancel: Boolean
        get() =
            status == DownloadManager.STATUS_PENDING ||
                status == DownloadManager.STATUS_RUNNING ||
                status == DownloadManager.STATUS_PAUSED
}

@Composable
private fun DownloadListDialog(
    downloads: List<BrowserDownload>,
    onDismiss: () -> Unit,
    onOpenDownload: (Long) -> Unit,
    onRefresh: () -> Unit,
    onCancelDownload: (Long) -> Unit,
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
                        if (item.canCancel) {
                            TextButton(onClick = { onCancelDownload(item.id) }) {
                                Text("Cancelar download")
                            }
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
    onRemoveHistory: (String) -> Unit,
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
                            IconButton(
                                onClick = {
                                    if (isBookmarks) {
                                        onRemoveBookmark(entry.url)
                                    } else {
                                        onRemoveHistory(entry.url)
                                    }
                                },
                            ) {
                                Icon(
                                    Icons.Default.DeleteOutline,
                                    contentDescription =
                                        if (isBookmarks) "Remover favorito" else "Remover do histórico",
                                )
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
