package com.velocity.app.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.webkit.URLUtil
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.velocity.app.VelocityApp
import com.velocity.app.browser.BrowserUrlHelper
import com.velocity.app.data.local.VelocitySettings
import com.velocity.app.data.model.BookmarkEntity
import com.velocity.app.data.model.BrowserTab
import com.velocity.app.data.model.DownloadEntity
import com.velocity.app.data.model.HistoryEntity
import com.velocity.app.data.model.PendingDownloadRequest
import com.velocity.app.data.model.SniffedMedia
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppDestination {
    DOWNLOADS,
    BROWSER,
    SETTINGS
}

class VelocityViewModel(application: Application) : AndroidViewModel(application) {
    private val container = (application as VelocityApp).container
    private val downloadDao = container.database.downloadDao()
    private val bookmarkDao = container.database.bookmarkDao()
    private val historyDao = container.database.historyDao()
    private val settingsStore = container.settingsStore

    val downloads: StateFlow<List<DownloadEntity>> = downloadDao.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val settings: StateFlow<VelocitySettings> = settingsStore.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), VelocitySettings())

    val bookmarks: StateFlow<List<BookmarkEntity>> = bookmarkDao.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val history: StateFlow<List<HistoryEntity>> = historyDao.observeRecent()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val speedSamples: StateFlow<List<Long>> = container.speedTracker.samples
    val totalSpeed: StateFlow<Long> = container.speedTracker.currentTotalSpeed

    private val _currentDestination = MutableStateFlow(AppDestination.DOWNLOADS)
    val currentDestination: StateFlow<AppDestination> = _currentDestination.asStateFlow()

    private val initialTab = BrowserTab(url = BrowserUrlHelper.GOOGLE_HOME, title = "Google")
    private val _tabs = MutableStateFlow(listOf(initialTab))
    val tabs: StateFlow<List<BrowserTab>> = _tabs.asStateFlow()

    private val _activeTabId = MutableStateFlow(initialTab.id)
    val activeTabId: StateFlow<String> = _activeTabId.asStateFlow()

    private val _sniffedByTab = MutableStateFlow<Map<String, List<SniffedMedia>>>(emptyMap())
    val sniffedByTab: StateFlow<Map<String, List<SniffedMedia>>> = _sniffedByTab.asStateFlow()

    private val _pendingDownload = MutableStateFlow<PendingDownloadRequest?>(null)
    val pendingDownload: StateFlow<PendingDownloadRequest?> = _pendingDownload.asStateFlow()

    private val _tabNavigateEvent = MutableStateFlow<Pair<String, String>?>(null)
    val tabNavigateEvent: StateFlow<Pair<String, String>?> = _tabNavigateEvent.asStateFlow()

    private val _closedTabIds = MutableStateFlow<List<String>>(emptyList())
    val closedTabIds: StateFlow<List<String>> = _closedTabIds.asStateFlow()

    fun selectDestination(dest: AppDestination) {
        _currentDestination.value = dest
    }

    fun openNewDownloadSheet(request: PendingDownloadRequest) {
        _pendingDownload.value = request
    }

    fun dismissNewDownloadSheet() {
        _pendingDownload.value = null
    }

    fun confirmDownload(
        url: String,
        fileName: String,
        mimeType: String,
        totalBytes: Long,
        threadCount: Int,
        wifiOnly: Boolean,
        headers: Map<String, String>,
        scheduledAtMillis: Long?
    ) {
        val currentSettings = settings.value
        container.controller.startNewDownload(
            url = url,
            fileName = fileName,
            mimeType = mimeType,
            totalBytes = totalBytes,
            threadCount = threadCount,
            wifiOnly = wifiOnly,
            destinationTreeUri = currentSettings.destinationTreeUri,
            destinationLabel = currentSettings.destinationLabel,
            headers = headers,
            scheduledAtMillis = scheduledAtMillis
        )
        _pendingDownload.value = null
        _currentDestination.value = AppDestination.DOWNLOADS
    }

    fun openUrlInBrowserFromSheet(url: String) {
        _pendingDownload.value = null
        val active = _tabs.value.find { it.id == _activeTabId.value }
        if (active != null) {
            navigateTab(active.id, url)
        } else {
            createTab(url = url, incognito = false)
        }
        _currentDestination.value = AppDestination.BROWSER
    }

    fun pauseDownload(id: String) = container.controller.pause(id)
    fun resumeDownload(id: String) = container.controller.resume(id)
    fun deleteDownload(id: String) = container.controller.delete(id)
    fun clearCompletedDownloads() = container.controller.clearCompleted()

    // --- Browser Tab Management ---
    fun createTab(url: String = BrowserUrlHelper.GOOGLE_HOME, incognito: Boolean = false): String {
        val tab = BrowserTab(
            url = url,
            title = if (incognito) "Incognito" else "Google",
            isIncognito = incognito
        )
        _tabs.update { it + tab }
        _activeTabId.value = tab.id
        return tab.id
    }

    fun selectTab(tabId: String) {
        if (_tabs.value.any { it.id == tabId }) {
            _activeTabId.value = tabId
        }
    }

    fun closeTab(tabId: String) {
        val current = _tabs.value
        val remaining = current.filterNot { it.id == tabId }
        _closedTabIds.update { it + tabId }
        _sniffedByTab.update { it - tabId }

        if (remaining.isEmpty()) {
            val fresh = BrowserTab(url = BrowserUrlHelper.GOOGLE_HOME, title = "Google")
            _tabs.value = listOf(fresh)
            _activeTabId.value = fresh.id
        } else {
            _tabs.value = remaining
            if (_activeTabId.value == tabId) {
                _activeTabId.value = remaining.last().id
            }
        }
    }

    fun acknowledgeClosedTabs(ids: List<String>) {
        _closedTabIds.update { current -> current.filterNot { it in ids } }
    }

    fun navigateTab(tabId: String, rawInput: String) {
        val resolved = BrowserUrlHelper.resolveInputToUrl(rawInput)
        _tabs.update { list ->
            list.map { if (it.id == tabId) it.copy(url = resolved, isLoading = true) else it }
        }
        _sniffedByTab.update { it - tabId }
        _tabNavigateEvent.value = tabId to resolved
    }

    fun clearNavigateEvent() {
        _tabNavigateEvent.value = null
    }

    fun updateTabState(
        tabId: String,
        url: String? = null,
        title: String? = null,
        progress: Int? = null,
        isLoading: Boolean? = null,
        canGoBack: Boolean? = null,
        canGoForward: Boolean? = null
    ) {
        _tabs.update { list ->
            list.map { tab ->
                if (tab.id != tabId) tab
                else tab.copy(
                    url = url ?: tab.url,
                    title = title?.takeIf { it.isNotBlank() } ?: tab.title,
                    progress = progress ?: tab.progress,
                    isLoading = isLoading ?: tab.isLoading,
                    canGoBack = canGoBack ?: tab.canGoBack,
                    canGoForward = canGoForward ?: tab.canGoForward
                )
            }
        }
    }

    fun incrementBlockedCount(tabId: String) {
        _tabs.update { list ->
            list.map { tab ->
                if (tab.id == tabId) tab.copy(blockedTrackersCount = tab.blockedTrackersCount + 1) else tab
            }
        }
    }

    fun toggleDesktopMode(tabId: String) {
        _tabs.update { list ->
            list.map { tab ->
                if (tab.id == tabId) tab.copy(isDesktopMode = !tab.isDesktopMode) else tab
            }
        }
    }

    fun recordPageHistory(tabId: String, title: String, url: String) {
        val tab = _tabs.value.find { it.id == tabId } ?: return
        if (tab.isIncognito) return
        if (!url.startsWith("http")) return
        viewModelScope.launch {
            historyDao.insert(
                HistoryEntity(
                    title = title.ifBlank { BrowserUrlHelper.extractHost(url) },
                    url = url
                )
            )
        }
    }

    fun toggleBookmark(title: String, url: String) {
        if (!url.startsWith("http")) return
        viewModelScope.launch {
            val exists = bookmarks.value.any { it.url == url }
            if (exists) {
                bookmarkDao.deleteByUrl(url)
            } else {
                bookmarkDao.insert(
                    BookmarkEntity(
                        title = title.ifBlank { BrowserUrlHelper.extractHost(url) },
                        url = url
                    )
                )
            }
        }
    }

    fun deleteBookmark(id: Long) {
        viewModelScope.launch { bookmarkDao.deleteById(id) }
    }

    fun clearHistory() {
        viewModelScope.launch { historyDao.clearAll() }
    }

    fun recordSniffedMedia(tabId: String, media: SniffedMedia) {
        _sniffedByTab.update { current ->
            val existing = current[tabId].orEmpty()
            if (existing.any { it.url == media.url }) current
            else current + (tabId to (listOf(media) + existing).take(30))
        }
    }

    fun clearSniffedMedia(tabId: String) {
        _sniffedByTab.update { it - tabId }
    }

    // --- Settings ---
    fun setDefaultThreads(threads: Int) = viewModelScope.launch { settingsStore.setDefaultThreads(threads) }
    fun setMaxSimultaneous(count: Int) = viewModelScope.launch { settingsStore.setMaxSimultaneous(count) }
    fun setWifiOnlyDefault(enabled: Boolean) = viewModelScope.launch { settingsStore.setWifiOnlyDefault(enabled) }
    fun setAdBlockEnabled(enabled: Boolean) = viewModelScope.launch { settingsStore.setAdBlockEnabled(enabled) }
    fun setAutoCatchDownloads(enabled: Boolean) = viewModelScope.launch { settingsStore.setAutoCatchDownloads(enabled) }
    fun setForceCrystalDarkWeb(enabled: Boolean) = viewModelScope.launch { settingsStore.setForceCrystalDarkWeb(enabled) }
    fun setDestinationFolder(treeUri: String?, label: String) =
        viewModelScope.launch { settingsStore.setDestinationFolder(treeUri, label) }

    // --- Share from Chrome / External Intent Handling ---
    fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        val extractedUrl: String? = when (intent.action) {
            Intent.ACTION_SEND -> {
                val text = intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty()
                Regex("https?://\\S+").find(text)?.value
            }
            Intent.ACTION_VIEW -> intent.dataString
            else -> null
        }
        if (extractedUrl.isNullOrBlank()) return
        if (!extractedUrl.startsWith("http://", true) && !extractedUrl.startsWith("https://", true)) return

        val guessedName = URLUtil.guessFileName(extractedUrl, null, null)
            .ifBlank { Uri.parse(extractedUrl).lastPathSegment ?: "shared_download" }

        openNewDownloadSheet(
            PendingDownloadRequest(
                url = extractedUrl,
                suggestedFileName = guessedName,
                sourceLabel = if (intent.action == Intent.ACTION_SEND) "Shared from Chrome" else "External Link"
            )
        )
    }
}
