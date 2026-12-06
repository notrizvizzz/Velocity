package com.velocity.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.zIndex
import androidx.core.content.ContextCompat
import androidx.documentfile.provider.DocumentFile
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.velocity.app.data.model.DownloadStatus
import com.velocity.app.ui.AppDestination
import com.velocity.app.ui.VelocityViewModel
import com.velocity.app.ui.components.CrystalBackground
import com.velocity.app.ui.components.CrystalFloatingNavBar
import com.velocity.app.ui.screens.BrowserScreen
import com.velocity.app.ui.screens.DownloadsScreen
import com.velocity.app.ui.screens.NewDownloadSheet
import com.velocity.app.ui.screens.SettingsScreen
import com.velocity.app.ui.theme.VelocityCrystalTheme

class MainActivity : ComponentActivity() {
    private val viewModel: VelocityViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        viewModel.handleIncomingIntent(intent)

        setContent {
            VelocityCrystalTheme {
                VelocityRoot(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        viewModel.handleIncomingIntent(intent)
    }
}

@Composable
private fun VelocityRoot(viewModel: VelocityViewModel) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val downloads by viewModel.downloads.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val speedSamples by viewModel.speedSamples.collectAsStateWithLifecycle()
    val totalSpeed by viewModel.totalSpeed.collectAsStateWithLifecycle()
    val currentDest by viewModel.currentDestination.collectAsStateWithLifecycle()
    val tabs by viewModel.tabs.collectAsStateWithLifecycle()
    val activeTabId by viewModel.activeTabId.collectAsStateWithLifecycle()
    val sniffedByTab by viewModel.sniffedByTab.collectAsStateWithLifecycle()
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val pendingDownload by viewModel.pendingDownload.collectAsStateWithLifecycle()
    val tabNavigateEvent by viewModel.tabNavigateEvent.collectAsStateWithLifecycle()
    val closedTabIds by viewModel.closedTabIds.collectAsStateWithLifecycle()

    val activeTab = tabs.find { it.id == activeTabId }
    val isIncognito = currentDest == AppDestination.BROWSER && (activeTab?.isIncognito == true)

    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    val folderPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            }
            val doc = DocumentFile.fromTreeUri(context, uri)
            val label = doc?.name?.takeIf { it.isNotBlank() } ?: "Custom Folder"
            viewModel.setDestinationFolder(uri.toString(), label)
        }
    }

    val activeCount = downloads.count {
        it.statusEnum == DownloadStatus.DOWNLOADING ||
            it.statusEnum == DownloadStatus.FETCHING_META ||
            it.statusEnum == DownloadStatus.QUEUED
    }

    var hasOpenedBrowser by remember { mutableStateOf(false) }
    LaunchedEffect(currentDest) {
        if (currentDest == AppDestination.BROWSER) {
            hasOpenedBrowser = true
        }
    }

    CrystalBackground(isIncognito = isIncognito) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Keep BrowserScreen alive once opened so tabs & WebViews preserve state
            if (hasOpenedBrowser || currentDest == AppDestination.BROWSER) {
                val isBrowserActive = currentDest == AppDestination.BROWSER
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(if (isBrowserActive) 1f else 0f)
                        .alpha(if (isBrowserActive) 1f else 0f)
                ) {
                    BrowserScreen(
                        isBrowserVisible = isBrowserActive,
                        tabs = tabs,
                        activeTabId = activeTabId,
                        sniffedMediaByTab = sniffedByTab,
                        bookmarks = bookmarks,
                        history = history,
                        settings = settings,
                        tabNavigateEvent = tabNavigateEvent,
                        closedTabIds = closedTabIds,
                        onConsumeNavigateEvent = viewModel::clearNavigateEvent,
                        onAcknowledgeClosedTabs = viewModel::acknowledgeClosedTabs,
                        onSelectTab = viewModel::selectTab,
                        onCreateTab = viewModel::createTab,
                        onCloseTab = viewModel::closeTab,
                        onNavigateTab = viewModel::navigateTab,
                        onUpdateTab = viewModel::updateTabState,
                        onIncrementBlocked = viewModel::incrementBlockedCount,
                        onToggleDesktopMode = viewModel::toggleDesktopMode,
                        onRecordHistory = viewModel::recordPageHistory,
                        onToggleBookmark = viewModel::toggleBookmark,
                        onDeleteBookmark = viewModel::deleteBookmark,
                        onClearHistory = viewModel::clearHistory,
                        onSniffedMedia = viewModel::recordSniffedMedia,
                        onTriggerDownload = viewModel::openNewDownloadSheet
                    )
                }
            }

            AnimatedVisibility(
                visible = currentDest == AppDestination.DOWNLOADS,
                enter = fadeIn(tween(200)),
                exit = fadeOut(tween(180)),
                modifier = Modifier.zIndex(2f)
            ) {
                DownloadsScreen(
                    downloads = downloads,
                    speedSamples = speedSamples,
                    totalSpeed = totalSpeed,
                    onAddUrlClick = viewModel::openNewDownloadSheet,
                    onPause = viewModel::pauseDownload,
                    onResume = viewModel::resumeDownload,
                    onDelete = viewModel::deleteDownload,
                    onClearCompleted = viewModel::clearCompletedDownloads,
                    onOpenBrowser = { viewModel.selectDestination(AppDestination.BROWSER) }
                )
            }

            AnimatedVisibility(
                visible = currentDest == AppDestination.SETTINGS,
                enter = fadeIn(tween(200)),
                exit = fadeOut(tween(180)),
                modifier = Modifier.zIndex(2f)
            ) {
                SettingsScreen(
                    settings = settings,
                    onSetDefaultThreads = viewModel::setDefaultThreads,
                    onSetMaxSimultaneous = viewModel::setMaxSimultaneous,
                    onSetWifiOnlyDefault = viewModel::setWifiOnlyDefault,
                    onSetAutoCatch = viewModel::setAutoCatchDownloads,
                    onSetAdBlock = viewModel::setAdBlockEnabled,
                    onSetForceDarkWeb = viewModel::setForceCrystalDarkWeb,
                    onPickFolder = { folderPickerLauncher.launch(null) },
                    onResetFolder = { viewModel.setDestinationFolder(null, "Downloads/Velocity") },
                    onClearHistory = viewModel::clearHistory
                )
            }

            CrystalFloatingNavBar(
                current = currentDest,
                activeDownloadsCount = activeCount,
                onSelect = viewModel::selectDestination,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .zIndex(3f)
            )
        }

        val pending = pendingDownload
        if (pending != null) {
            NewDownloadSheet(
                request = pending,
                settings = settings,
                onDismiss = viewModel::dismissNewDownloadSheet,
                onPickFolder = { folderPickerLauncher.launch(null) },
                onOpenInBrowser = viewModel::openUrlInBrowserFromSheet,
                onConfirm = viewModel::confirmDownload
            )
        }
    }
}
