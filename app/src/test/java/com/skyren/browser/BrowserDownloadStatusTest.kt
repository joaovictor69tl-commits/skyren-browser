package com.skyren.browser

import android.app.DownloadManager
import org.junit.Assert.assertEquals
import org.junit.Test

class BrowserDownloadStatusTest {
    @Test
    fun reportsCompletedAndPendingDownloads() {
        assertEquals("Concluído", downloadStatusLabel(DownloadManager.STATUS_SUCCESSFUL, 0))
        assertEquals("Na fila", downloadStatusLabel(DownloadManager.STATUS_PENDING, 0))
    }

    @Test
    fun explainsFailedDownloadReason() {
        assertEquals(
            "Falhou: espaço insuficiente",
            downloadStatusLabel(DownloadManager.STATUS_FAILED, DownloadManager.ERROR_INSUFFICIENT_SPACE),
        )
    }

    @Test
    fun explainsPausedDownloadReason() {
        assertEquals(
            "Pausado: aguardando rede",
            downloadStatusLabel(DownloadManager.STATUS_PAUSED, DownloadManager.PAUSED_WAITING_FOR_NETWORK),
        )
    }
}
