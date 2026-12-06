package com.velocity.app.ui.screens

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.os.Build
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.URLUtil
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.velocity.app.browser.AdBlocker
import com.velocity.app.browser.BrowserUrlHelper
import com.velocity.app.browser.MediaSniffer
import com.velocity.app.data.local.VelocitySettings
import com.velocity.app.data.model.BookmarkEntity
import com.velocity.app.data.model.BrowserTab
import com.velocity.app.data.model.HistoryEntity
import com.velocity.app.data.model.PendingDownloadRequest
import com.velocity.app.data.model.SniffedMedia
import com.velocity.app.ui.components.CrystalGlassCard
import com.velocity.app.ui.theme.CrystalColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrowserScreen(
    isBrowserVisible: Boolean,
    tabs: List<BrowserTab>,
    activeTabId: String,
    sniffedMediaByTab: Map<String, List<SniffedMedia>>,
    bookmarks: List<BookmarkEntity>,
    history: List<HistoryEntity>,
    settings: VelocitySettings,
    tabNavigateEvent: Pair<String, String>?,
    closedTabIds: List<String>,
    onConsumeNavigateEvent: () -> Unit,
    onAcknowledgeClosedTabs: (List<String>) -> Unit,
    onSelectTab: (String) -> Unit,
    onCreateTab: (url: String, incognito: Boolean) -> Unit,
    onCloseTab: (String) -> Unit,
    onNavigateTab: (String, String) -> Unit,
    onUpdateTab: (
        tabId: String,
        url: String?,
        title: String?,
        progress: Int?,
        isLoading: Boolean?,
        canGoBack: Boolean?,
        canGoForward: Boolean?
    ) -> Unit,
    onIncrementBlocked: (String) -> Unit,
    onToggleDesktopMode: (String) -> Unit,
    onRecordHistory: (String, String, String) -> Unit,
    onToggleBookmark: (String, String) -> Unit,
    onDeleteBookmark: (Long) -> Unit,
    onClearHistory: () -> Unit,
    onSniffedMedia: (String, SniffedMedia) -> Unit,
    onTriggerDownload: (PendingDownloadRequest) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current

    val activeTab = tabs.find { it.id == activeTabId } ?: tabs.first()
    val sniffedForActive = sniffedMediaByTab[activeTab.id].orEmpty()
    val isBookmarked = bookmarks.any { it.url == activeTab.url }

    var urlBarText by remember(activeTab.id, activeTab.url) { mutableStateOf(activeTab.url) }
    var showMenu by remember { mutableStateOf(false) }
    var showTabsSheet by remember { mutableStateOf(false) }
    var showSnifferSheet by remember { mutableStateOf(false) }
    var showBookmarksSheet by remember { mutableStateOf(false) }
    var showHistorySheet by remember { mutableStateOf(false) }

    val webViewPool = remember { mutableStateMapOf<String, WebView>() }
    val currentSettings by rememberUpdatedState(settings)

    // Clean up closed tabs' WebViews
    LaunchedEffect(closedTabIds) {
        if (closedTabIds.isNotEmpty()) {
            closedTabIds.forEach { id ->
                webViewPool.remove(id)?.let { wv ->
                    wv.stopLoading()
                    wv.clearHistory()
                    wv.destroy()
                }
            }
            onAcknowledgeClosedTabs(closedTabIds)
        }
    }

    // Handle programmatic navigation into a tab (e.g. from Shared Link -> Open Web)
    LaunchedEffect(tabNavigateEvent) {
        val evt = tabNavigateEvent ?: return@LaunchedEffect
        webViewPool[evt.first]?.loadUrl(evt.second)
        onConsumeNavigateEvent()
    }

    // Cleanup entire pool when BrowserScreen leaves composition permanently
    DisposableEffect(Unit) {
        onDispose {
            webViewPool.values.forEach { wv ->
                wv.stopLoading()
                wv.destroy()
            }
            webViewPool.clear()
        }
    }

    // Handle system Back inside WebView
    BackHandler(enabled = isBrowserVisible && activeTab.canGoBack) {
        webViewPool[activeTab.id]?.goBack()
    }

    val activeWebView = remember(activeTab.id, activeTab.isDesktopMode, settings.forceCrystalDarkWeb) {
        val existing = webViewPool[activeTab.id]
        val wv = existing ?: createConfiguredWebView(
            context = context,
            tab = activeTab,
            settingsProvider = { currentSettings },
            onUpdateTab = onUpdateTab,
            onIncrementBlocked = onIncrementBlocked,
            onRecordHistory = onRecordHistory,
            onSniffedMedia = onSniffedMedia,
            onTriggerDownload = onTriggerDownload
        ).also {
            webViewPool[activeTab.id] = it
            it.loadUrl(activeTab.url)
        }

        // Apply live Desktop / Dark settings
        val desiredUa = if (activeTab.isDesktopMode) {
            BrowserUrlHelper.DESKTOP_USER_AGENT
        } else {
            BrowserUrlHelper.MOBILE_USER_AGENT
        }
        if (wv.settings.userAgentString != desiredUa) {
            wv.settings.userAgentString = desiredUa
            wv.settings.useWideViewPort = true
            wv.settings.loadWithOverviewMode = true
            wv.reload()
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            wv.settings.isAlgorithmicDarkeningAllowed = settings.forceCrystalDarkWeb
        }
        wv
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Crystal Omnibox Toolbar
            CrystalGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                cornerRadius = 20.dp,
                glowActive = activeTab.isLoading || activeTab.isIncognito,
                glowColor = if (activeTab.isIncognito) CrystalColors.MagentaSpark else CrystalColors.CyanGlow,
                containerColor = if (activeTab.isIncognito) CrystalColors.GlassSurfaceIncognito else CrystalColors.GlassSurfaceElevated
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                if (activeWebView.canGoBack()) activeWebView.goBack()
                            },
                            enabled = activeTab.canGoBack,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ArrowBack,
                                contentDescription = "Back",
                                tint = if (activeTab.canGoBack) CrystalColors.TextPrimary else CrystalColors.TextMuted,
                                modifier = Modifier.size(19.dp)
                            )
                        }

                        // Google Omnibox Input
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.Black.copy(alpha = 0.28f))
                                .border(
                                    1.dp,
                                    if (activeTab.isIncognito) CrystalColors.MagentaSpark.copy(alpha = 0.4f)
                                    else Color.White.copy(alpha = 0.12f),
                                    RoundedCornerShape(14.dp)
                                )
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (activeTab.isIncognito) Icons.Rounded.VisibilityOff else Icons.Rounded.Public,
                                contentDescription = null,
                                tint = if (activeTab.isIncognito) CrystalColors.MagentaSpark else CrystalColors.CyanGlow,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            BasicTextField(
                                value = urlBarText,
                                onValueChange = { urlBarText = it },
                                singleLine = true,
                                textStyle = TextStyle(
                                    color = CrystalColors.TextPrimary,
                                    fontSize = 13.5.sp
                                ),
                                cursorBrush = SolidColor(CrystalColors.CyanGlow),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                                keyboardActions = KeyboardActions(
                                    onGo = {
                                        focusManager.clearFocus()
                                        val target = BrowserUrlHelper.resolveInputToUrl(urlBarText)
                                        onNavigateTab(activeTab.id, target)
                                        activeWebView.loadUrl(target)
                                    }
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            if (activeTab.blockedTrackersCount > 0 && settings.adBlockEnabled) {
                                Spacer(Modifier.width(4.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(CrystalColors.EmeraldDone.copy(alpha = 0.16f))
                                        .padding(horizontal = 5.dp, vertical = 2.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Shield,
                                        null,
                                        tint = CrystalColors.EmeraldDone,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Spacer(Modifier.width(2.dp))
                                    Text(
                                        text = activeTab.blockedTrackersCount.toString(),
                                        color = CrystalColors.EmeraldDone,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        // Refresh / Stop
                        IconButton(
                            onClick = {
                                if (activeTab.isLoading) activeWebView.stopLoading()
                                else activeWebView.reload()
                            },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = if (activeTab.isLoading) Icons.Rounded.Close else Icons.Rounded.Refresh,
                                contentDescription = "Reload",
                                tint = CrystalColors.CyanGlow,
                                modifier = Modifier.size(19.dp)
                            )
                        }

                        // Tab Count Crystal Square
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 2.dp)
                                .size(26.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .border(1.5.dp, CrystalColors.CyanGlow, RoundedCornerShape(8.dp))
                                .clickable { showTabsSheet = true },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = tabs.size.toString(),
                                color = CrystalColors.CyanGlow,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        // Browser overflow menu
                        Box {
                            IconButton(
                                onClick = { showMenu = true },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.MoreVert,
                                    contentDescription = "Menu",
                                    tint = CrystalColors.TextPrimary,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            DropdownMenu(
                                expanded = showMenu,
                                onDismissRequest = { showMenu = false },
                                modifier = Modifier.background(Color(0xFF0E172D))
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Forward", color = CrystalColors.TextPrimary) },
                                    leadingIcon = { Icon(Icons.Rounded.ArrowForward, null, tint = CrystalColors.CyanGlow) },
                                    enabled = activeTab.canGoForward,
                                    onClick = {
                                        showMenu = false
                                        activeWebView.goForward()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Google Home", color = CrystalColors.TextPrimary) },
                                    leadingIcon = { Icon(Icons.Rounded.Home, null, tint = CrystalColors.CyanGlow) },
                                    onClick = {
                                        showMenu = false
                                        onNavigateTab(activeTab.id, BrowserUrlHelper.GOOGLE_HOME)
                                        activeWebView.loadUrl(BrowserUrlHelper.GOOGLE_HOME)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("New Tab", color = CrystalColors.TextPrimary) },
                                    leadingIcon = { Icon(Icons.Rounded.Add, null, tint = CrystalColors.CyanGlow) },
                                    onClick = {
                                        showMenu = false
                                        onCreateTab(BrowserUrlHelper.GOOGLE_HOME, false)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("New Incognito Tab", color = CrystalColors.MagentaSpark) },
                                    leadingIcon = { Icon(Icons.Rounded.VisibilityOff, null, tint = CrystalColors.MagentaSpark) },
                                    onClick = {
                                        showMenu = false
                                        onCreateTab(BrowserUrlHelper.GOOGLE_HOME, true)
                                    }
                                )
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            if (activeTab.isDesktopMode) "Mobile Site" else "Desktop Site",
                                            color = CrystalColors.TextPrimary
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            if (activeTab.isDesktopMode) Icons.Rounded.PhoneAndroid else Icons.Rounded.DesktopWindows,
                                            null,
                                            tint = CrystalColors.IceBlue
                                        )
                                    },
                                    onClick = {
                                        showMenu = false
                                        onToggleDesktopMode(activeTab.id)
                                    }
                                )
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            if (isBookmarked) "Remove Bookmark" else "Bookmark Page",
                                            color = CrystalColors.TextPrimary
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                            null,
                                            tint = CrystalColors.AmberRetry
                                        )
                                    },
                                    onClick = {
                                        showMenu = false
                                        onToggleBookmark(activeTab.title, activeTab.url)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Bookmarks", color = CrystalColors.TextPrimary) },
                                    leadingIcon = { Icon(Icons.Rounded.Bookmark, null, tint = CrystalColors.TextSecondary) },
                                    onClick = {
                                        showMenu = false
                                        showBookmarksSheet = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("History", color = CrystalColors.TextPrimary) },
                                    leadingIcon = { Icon(Icons.Rounded.History, null, tint = CrystalColors.TextSecondary) },
                                    onClick = {
                                        showMenu = false
                                        showHistorySheet = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Download Page URL", color = CrystalColors.CyanGlow) },
                                    leadingIcon = { Icon(Icons.Rounded.Download, null, tint = CrystalColors.CyanGlow) },
                                    onClick = {
                                        showMenu = false
                                        onTriggerDownload(
                                            PendingDownloadRequest(
                                                url = activeTab.url,
                                                suggestedFileName = URLUtil.guessFileName(activeTab.url, null, null),
                                                sourceLabel = "Browser Page"
                                            )
                                        )
                                    }
                                )
                            }
                        }
                    }

                    if (activeTab.isLoading) {
                        LinearProgressIndicator(
                            progress = { (activeTab.progress / 100f).coerceIn(0.05f, 1f) },
                            color = if (activeTab.isIncognito) CrystalColors.MagentaSpark else CrystalColors.CyanGlow,
                            trackColor = Color.Transparent,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.5.dp)
                        )
                    }
                }
            }

            // Real WebView surface
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(bottom = 82.dp)
            ) {
                AndroidView(
                    factory = { ctx -> FrameLayout(ctx) },
                    update = { container ->
                        container.visibility = if (isBrowserVisible) View.VISIBLE else View.GONE
                        if (container.getChildAt(0) !== activeWebView) {
                            (activeWebView.parent as? ViewGroup)?.removeView(activeWebView)
                            container.removeAllViews()
                            container.addView(
                                activeWebView,
                                FrameLayout.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                            )
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        // Pulsing Glowing Media Sniffer Pill
        AnimatedVisibility(
            visible = sniffedForActive.isNotEmpty(),
            enter = fadeIn() + scaleIn(),
            exit = fadeOut() + scaleOut(),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 18.dp, bottom = 96.dp)
        ) {
            SnifferFloatingPill(
                count = sniffedForActive.size,
                onClick = { showSnifferSheet = true }
            )
        }
    }

    // Tab Switcher Sheet
    if (showTabsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showTabsSheet = false },
            containerColor = Color(0xFF0B1224),
            contentColor = CrystalColors.TextPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .padding(bottom = 26.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Open Tabs (${tabs.size})", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = CrystalColors.MagentaSpark.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, CrystalColors.MagentaSpark.copy(alpha = 0.45f)),
                            modifier = Modifier.clickable {
                                showTabsSheet = false
                                onCreateTab(BrowserUrlHelper.GOOGLE_HOME, true)
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.VisibilityOff, null, tint = CrystalColors.MagentaSpark, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Incognito", color = CrystalColors.MagentaSpark, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = CrystalColors.CyanGlow.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, CrystalColors.BorderCyan),
                            modifier = Modifier.clickable {
                                showTabsSheet = false
                                onCreateTab(BrowserUrlHelper.GOOGLE_HOME, false)
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Add, null, tint = CrystalColors.CyanGlow, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("New Tab", color = CrystalColors.CyanGlow, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 12.dp)
                ) {
                    items(tabs, key = { it.id }) { tab ->
                        val selected = tab.id == activeTab.id
                        CrystalGlassCard(
                            cornerRadius = 16.dp,
                            glowActive = selected,
                            glowColor = if (tab.isIncognito) CrystalColors.MagentaSpark else CrystalColors.CyanGlow,
                            onClick = {
                                onSelectTab(tab.id)
                                showTabsSheet = false
                            }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (tab.isIncognito) Icons.Rounded.VisibilityOff else Icons.Rounded.Public,
                                    contentDescription = null,
                                    tint = if (tab.isIncognito) CrystalColors.MagentaSpark else CrystalColors.CyanGlow,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = tab.title,
                                        color = CrystalColors.TextPrimary,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = tab.url,
                                        color = CrystalColors.TextSecondary,
                                        fontSize = 11.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(onClick = { onCloseTab(tab.id) }) {
                                    Icon(Icons.Rounded.Close, "Close Tab", tint = CrystalColors.TextSecondary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Media Sniffer Sheet
    if (showSnifferSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSnifferSheet = false },
            containerColor = Color(0xFF0B1224),
            contentColor = CrystalColors.TextPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .padding(bottom = 26.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Bolt, null, tint = CrystalColors.CyanGlow)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Detected Media (${sniffedForActive.size})",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Tap any stream to boost download with up to 16 connections.",
                    color = CrystalColors.TextSecondary,
                    fontSize = 12.5.sp
                )
                Spacer(Modifier.height(12.dp))
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(sniffedForActive, key = { it.url }) { media ->
                        CrystalGlassCard(
                            cornerRadius = 16.dp,
                            glowActive = true,
                            onClick = {
                                showSnifferSheet = false
                                onTriggerDownload(
                                    PendingDownloadRequest(
                                        url = media.url,
                                        suggestedFileName = media.title,
                                        mimeType = media.mimeType,
                                        totalBytes = media.fileSizeBytes,
                                        headers = media.headers,
                                        sourceLabel = "Media Sniffer"
                                    )
                                )
                            }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (media.mimeType.startsWith("audio/")) Icons.Rounded.MusicNote else Icons.Rounded.Movie,
                                    contentDescription = null,
                                    tint = CrystalColors.CyanGlow,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = media.title,
                                        color = CrystalColors.TextPrimary,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${media.mimeType} • ${BrowserUrlHelper.extractHost(media.url)}",
                                        color = CrystalColors.TextSecondary,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(Icons.Rounded.Download, null, tint = CrystalColors.CyanGlow)
                            }
                        }
                    }
                }
            }
        }
    }

    // Bookmarks Sheet
    if (showBookmarksSheet) {
        ModalBottomSheet(
            onDismissRequest = { showBookmarksSheet = false },
            containerColor = Color(0xFF0B1224),
            contentColor = CrystalColors.TextPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .padding(bottom = 26.dp)
            ) {
                Text("Bookmarks", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                if (bookmarks.isEmpty()) {
                    Text("No bookmarks saved yet.", color = CrystalColors.TextSecondary, fontSize = 13.sp)
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(bookmarks, key = { it.id }) { bm ->
                            CrystalGlassCard(
                                cornerRadius = 14.dp,
                                onClick = {
                                    showBookmarksSheet = false
                                    onNavigateTab(activeTab.id, bm.url)
                                    activeWebView.loadUrl(bm.url)
                                }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(bm.title, color = CrystalColors.TextPrimary, fontWeight = FontWeight.Medium, maxLines = 1)
                                        Text(bm.url, color = CrystalColors.TextSecondary, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    IconButton(onClick = { onDeleteBookmark(bm.id) }) {
                                        Icon(Icons.Rounded.DeleteOutline, null, tint = CrystalColors.TextSecondary)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // History Sheet
    if (showHistorySheet) {
        ModalBottomSheet(
            onDismissRequest = { showHistorySheet = false },
            containerColor = Color(0xFF0B1224),
            contentColor = CrystalColors.TextPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .padding(bottom = 26.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("History", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    if (history.isNotEmpty()) {
                        Text(
                            text = "Clear All",
                            color = CrystalColors.RoseError,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.clickable { onClearHistory() }
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                if (history.isEmpty()) {
                    Text("Browsing history is empty.", color = CrystalColors.TextSecondary, fontSize = 13.sp)
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(history, key = { it.id }) { h ->
                            CrystalGlassCard(
                                cornerRadius = 14.dp,
                                onClick = {
                                    showHistorySheet = false
                                    onNavigateTab(activeTab.id, h.url)
                                    activeWebView.loadUrl(h.url)
                                }
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp)
                                ) {
                                    Text(h.title, color = CrystalColors.TextPrimary, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(h.url, color = CrystalColors.TextSecondary, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SnifferFloatingPill(
    count: Int,
    onClick: () -> Unit
) {
    val pulse = rememberInfiniteTransition(label = "snifferPulse")
    val scale by pulse.animateFloat(
        initialValue = 1f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(950),
            repeatMode = RepeatMode.Reverse
        ),
        label = "snifferScale"
    )

    Box(
        modifier = Modifier
            .scale(scale)
            .clip(CircleShape)
            .background(
                Brush.horizontalGradient(
                    listOf(CrystalColors.VioletPrism, CrystalColors.CyanGlow)
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.55f), CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.Movie,
                contentDescription = "Detected media",
                tint = CrystalColors.AbyssTop,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = "$count Media Ready",
                color = CrystalColors.AbyssTop,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
private fun createConfiguredWebView(
    context: android.content.Context,
    tab: BrowserTab,
    settingsProvider: () -> VelocitySettings,
    onUpdateTab: (String, String?, String?, Int?, Boolean?, Boolean?, Boolean?) -> Unit,
    onIncrementBlocked: (String) -> Unit,
    onRecordHistory: (String, String, String) -> Unit,
    onSniffedMedia: (String, SniffedMedia) -> Unit,
    onTriggerDownload: (PendingDownloadRequest) -> Unit
): WebView {
    return WebView(context).apply {
        layoutParams = ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )

        settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = !tab.isIncognito
            databaseEnabled = !tab.isIncognito
            useWideViewPort = true
            loadWithOverviewMode = true
            builtInZoomControls = true
            displayZoomControls = false
            mediaPlaybackRequiresUserGesture = false
            mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            userAgentString = if (tab.isDesktopMode) {
                BrowserUrlHelper.DESKTOP_USER_AGENT
            } else {
                BrowserUrlHelper.MOBILE_USER_AGENT
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                isAlgorithmicDarkeningAllowed = settingsProvider().forceCrystalDarkWeb
            }
        }

        CookieManager.getInstance().setAcceptCookie(true)
        CookieManager.getInstance().setAcceptThirdPartyCookies(this, !tab.isIncognito)

        addJavascriptInterface(
            object {
                @JavascriptInterface
                fun onMediaFound(mediaUrl: String, pageTitle: String) {
                    val headers = buildMap {
                        CookieManager.getInstance().getCookie(mediaUrl)?.let { put("Cookie", it) }
                        put("User-Agent", settings.userAgentString)
                    }
                    post {
                        MediaSniffer.inspectUrl(
                            url = mediaUrl,
                            sourcePageUrl = url.orEmpty(),
                            pageTitle = pageTitle.ifBlank { title.orEmpty() },
                            headers = headers
                        )?.let { sniffed ->
                            onSniffedMedia(tab.id, sniffed)
                        }
                    }
                }
            },
            "VelocityBridge"
        )

        webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                onUpdateTab(tab.id, null, null, newProgress, newProgress < 100, view?.canGoBack(), view?.canGoForward())
            }

            override fun onReceivedTitle(view: WebView?, title: String?) {
                onUpdateTab(tab.id, null, title, null, null, view?.canGoBack(), view?.canGoForward())
            }
        }

        webViewClient = object : WebViewClient() {
            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                onUpdateTab(tab.id, url, null, 10, true, view?.canGoBack(), view?.canGoForward())
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                val pageTitle = view?.title.orEmpty()
                onUpdateTab(tab.id, url, pageTitle, 100, false, view?.canGoBack(), view?.canGoForward())
                if (!url.isNullOrBlank()) {
                    onRecordHistory(tab.id, pageTitle, url)
                }
                view?.evaluateJavascript(MediaSniffer.domSnifferScript, null)
            }

            override fun shouldInterceptRequest(
                view: WebView?,
                request: WebResourceRequest?
            ): WebResourceResponse? {
                val reqUrl = request?.url?.toString() ?: return null
                if (settingsProvider().adBlockEnabled && AdBlocker.shouldBlock(reqUrl)) {
                    post { onIncrementBlocked(tab.id) }
                    return AdBlocker.emptyResponse()
                }
                val headers = buildMap {
                    putAll(request.requestHeaders.orEmpty())
                    CookieManager.getInstance().getCookie(reqUrl)?.let { put("Cookie", it) }
                }
                MediaSniffer.inspectUrl(
                    url = reqUrl,
                    sourcePageUrl = tab.url,
                    pageTitle = tab.title,
                    headers = headers
                )?.let { sniffed ->
                    post { onSniffedMedia(tab.id, sniffed) }
                }
                return super.shouldInterceptRequest(view, request)
            }
        }

        setDownloadListener { url, userAgent, contentDisposition, mimetype, contentLength ->
            if (!settingsProvider().autoCatchDownloads) return@setDownloadListener
            val guessed = URLUtil.guessFileName(url, contentDisposition, mimetype)
            val headers = buildMap {
                if (!userAgent.isNullOrBlank()) put("User-Agent", userAgent)
                CookieManager.getInstance().getCookie(url)?.let { put("Cookie", it) }
                this@apply.url?.let { put("Referer", it) }
            }
            onTriggerDownload(
                PendingDownloadRequest(
                    url = url,
                    suggestedFileName = guessed,
                    mimeType = mimetype ?: "application/octet-stream",
                    totalBytes = contentLength,
                    headers = headers,
                    sourceLabel = "Auto-Caught"
                )
            )
        }
    }
}
