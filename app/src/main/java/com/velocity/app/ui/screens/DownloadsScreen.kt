package com.velocity.app.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.velocity.app.data.model.ChunkState
import com.velocity.app.data.model.DownloadEntity
import com.velocity.app.data.model.DownloadStatus
import com.velocity.app.data.model.FileCategory
import com.velocity.app.data.model.PendingDownloadRequest
import com.velocity.app.engine.ChunkSerializer
import com.velocity.app.ui.components.CrystalChunkMatrix
import com.velocity.app.ui.components.CrystalGlassCard
import com.velocity.app.ui.components.CrystalSpeedGraph
import com.velocity.app.ui.theme.CrystalColors
import com.velocity.app.util.Formatters
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class FilterChipItem(val label: String, val category: FileCategory? = null, val scheduledOnly: Boolean = false) {
    ALL("All", FileCategory.ALL),
    SCHEDULED("Scheduled", scheduledOnly = true),
    VIDEO("Video", FileCategory.VIDEO),
    AUDIO("Audio", FileCategory.AUDIO),
    DOCS("Docs", FileCategory.DOCS),
    APK("APKs", FileCategory.APK),
    ARCHIVE("Archives", FileCategory.ARCHIVE),
    IMAGE("Images", FileCategory.IMAGE),
    OTHER("Other", FileCategory.OTHER)
}

@Composable
fun DownloadsScreen(
    downloads: List<DownloadEntity>,
    speedSamples: List<Long>,
    totalSpeed: Long,
    onAddUrlClick: (PendingDownloadRequest) -> Unit,
    onPause: (String) -> Unit,
    onResume: (String) -> Unit,
    onDelete: (String) -> Unit,
    onClearCompleted: () -> Unit,
    onOpenBrowser: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf(FilterChipItem.ALL) }
    var expandedId by remember { mutableStateOf<String?>(null) }

    val activeDownloads = remember(downloads) {
        downloads.filter {
            it.statusEnum == DownloadStatus.DOWNLOADING ||
                it.statusEnum == DownloadStatus.FETCHING_META ||
                it.statusEnum == DownloadStatus.QUEUED
        }
    }

    val filteredDownloads = remember(downloads, searchQuery, selectedFilter) {
        downloads.filter { item ->
            val matchesQuery = searchQuery.isBlank() ||
                item.fileName.contains(searchQuery, ignoreCase = true) ||
                item.url.contains(searchQuery, ignoreCase = true)
            val matchesFilter = when {
                selectedFilter.scheduledOnly -> item.statusEnum == DownloadStatus.SCHEDULED
                selectedFilter.category == null || selectedFilter.category == FileCategory.ALL -> true
                else -> item.categoryEnum == selectedFilter.category
            }
            matchesQuery && matchesFilter
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "VELOCITY",
                        color = CrystalColors.TextPrimary,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.6.sp
                    )
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = CrystalColors.CyanGlow.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, CrystalColors.CyanGlow.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = "16X",
                            color = CrystalColors.CyanGlow,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = "${downloads.size} total • ${downloads.count { it.statusEnum == DownloadStatus.COMPLETED }} completed",
                    color = CrystalColors.TextSecondary,
                    fontSize = 12.sp
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (downloads.any { it.statusEnum == DownloadStatus.COMPLETED }) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White.copy(alpha = 0.06f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.15f)),
                        modifier = Modifier.clickable { onClearCompleted() }
                    ) {
                        Text(
                            text = "Clear",
                            color = CrystalColors.TextSecondary,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(CrystalColors.VioletPrism, CrystalColors.CyanGlow)
                            )
                        )
                        .clickable {
                            onAddUrlClick(
                                PendingDownloadRequest(
                                    url = "",
                                    suggestedFileName = "",
                                    sourceLabel = "Manual URL"
                                )
                            )
                        }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Add URL",
                            tint = CrystalColors.AbyssTop,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Add Link",
                            color = CrystalColors.AbyssTop,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 108.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                CrystalSpeedGraph(
                    samples = speedSamples,
                    currentSpeedBytesPerSec = totalSpeed,
                    activeCount = activeDownloads.size
                )
            }

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search downloads...", color = CrystalColors.TextMuted) },
                    leadingIcon = {
                        Icon(Icons.Rounded.Search, null, tint = CrystalColors.CyanGlow)
                    },
                    singleLine = true,
                    colors = crystalFieldColors(),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChipItem.entries.forEach { chip ->
                        val selected = selectedFilter == chip
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (selected) Brush.horizontalGradient(
                                        listOf(
                                            CrystalColors.CyanGlow.copy(alpha = 0.25f),
                                            CrystalColors.VioletPrism.copy(alpha = 0.22f)
                                        )
                                    ) else Brush.horizontalGradient(
                                        listOf(Color.White.copy(alpha = 0.05f), Color.White.copy(alpha = 0.05f))
                                    )
                                )
                                .border(
                                    1.dp,
                                    if (selected) CrystalColors.CyanGlow.copy(alpha = 0.65f)
                                    else Color.White.copy(alpha = 0.12f),
                                    RoundedCornerShape(14.dp)
                                )
                                .clickable { selectedFilter = chip }
                                .padding(horizontal = 14.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = chip.label,
                                color = if (selected) CrystalColors.CyanGlow else CrystalColors.TextSecondary,
                                fontSize = 12.5.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                            )
                        }
                    }
                }
            }

            if (filteredDownloads.isEmpty()) {
                item {
                    CrystalGlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                        cornerRadius = 22.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bolt,
                                contentDescription = null,
                                tint = CrystalColors.CyanGlow,
                                modifier = Modifier.size(40.dp)
                            )
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = "No Downloads Here Yet",
                                color = CrystalColors.TextPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Browse with Google in Velocity, sniff videos on any site, or share a link from Chrome.",
                                color = CrystalColors.TextSecondary,
                                fontSize = 13.sp
                            )
                            Spacer(Modifier.height(14.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(CrystalColors.CyanGlow.copy(alpha = 0.16f))
                                    .border(1.dp, CrystalColors.BorderCyan, RoundedCornerShape(14.dp))
                                    .clickable { onOpenBrowser() }
                                    .padding(horizontal = 16.dp, vertical = 9.dp)
                            ) {
                                Text(
                                    text = "Open Velocity Browser",
                                    color = CrystalColors.CyanGlow,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                }
            } else {
                items(filteredDownloads, key = { it.id }) { item ->
                    DownloadItemCard(
                        item = item,
                        expanded = expandedId == item.id,
                        onToggleExpand = {
                            expandedId = if (expandedId == item.id) null else item.id
                        },
                        onPause = { onPause(item.id) },
                        onResume = { onResume(item.id) },
                        onDelete = { onDelete(item.id) },
                        onOpenFile = { openDownloadedFile(context, item) },
                        onShareFile = { shareDownload(context, item) }
                    )
                }
            }
        }
    }
}

@Composable
private fun DownloadItemCard(
    item: DownloadEntity,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onDelete: () -> Unit,
    onOpenFile: () -> Unit,
    onShareFile: () -> Unit
) {
    val status = item.statusEnum
    val isActive = status == DownloadStatus.DOWNLOADING || status == DownloadStatus.FETCHING_META
    val isCompleted = status == DownloadStatus.COMPLETED
    val chunks = remember(item.chunksJson) { ChunkSerializer.decodeChunks(item.chunksJson) }

    val glowColor = when (status) {
        DownloadStatus.DOWNLOADING, DownloadStatus.FETCHING_META -> CrystalColors.CyanGlow
        DownloadStatus.COMPLETED -> CrystalColors.EmeraldDone
        DownloadStatus.FAILED -> CrystalColors.RoseError
        DownloadStatus.SCHEDULED -> CrystalColors.VioletPrism
        else -> CrystalColors.IceBlue
    }

    CrystalGlassCard(
        cornerRadius = 20.dp,
        glowActive = isActive,
        glowColor = glowColor,
        onClick = onToggleExpand
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(glowColor.copy(alpha = 0.14f))
                        .border(1.dp, glowColor.copy(alpha = 0.35f), RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = categoryIcon(item.categoryEnum),
                        contentDescription = null,
                        tint = glowColor,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Spacer(Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.fileName,
                        color = CrystalColors.TextPrimary,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    val sizeText = if (item.totalBytes > 0L) {
                        "${Formatters.formatBytes(item.downloadedBytes)} / ${Formatters.formatBytes(item.totalBytes)}"
                    } else {
                        Formatters.formatBytes(item.downloadedBytes)
                    }
                    val statusDetail = when (status) {
                        DownloadStatus.DOWNLOADING -> "${Formatters.formatSpeed(item.speedBytesPerSec)} • ETA ${Formatters.formatEta(item.etaSeconds)}"
                        DownloadStatus.FETCHING_META -> "Probing server ranges..."
                        DownloadStatus.QUEUED -> "Queued (${item.threadCount} threads)"
                        DownloadStatus.SCHEDULED -> {
                            val t = item.scheduledAtMillis?.let {
                                SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(Date(it))
                            } ?: "Scheduled"
                            "Scheduled • $t"
                        }
                        DownloadStatus.PAUSED -> item.errorMessage ?: "Paused"
                        DownloadStatus.COMPLETED -> "Completed • ${item.destinationLabel}"
                        DownloadStatus.FAILED -> item.errorMessage ?: "Failed"
                    }
                    Text(
                        text = "$sizeText • $statusDetail",
                        color = if (status == DownloadStatus.FAILED) CrystalColors.RoseError else CrystalColors.TextSecondary,
                        fontSize = 11.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Action icon
                when (status) {
                    DownloadStatus.DOWNLOADING, DownloadStatus.FETCHING_META, DownloadStatus.QUEUED -> {
                        IconButton(onClick = onPause) {
                            Icon(Icons.Rounded.Pause, "Pause", tint = CrystalColors.CyanGlow)
                        }
                    }
                    DownloadStatus.PAUSED, DownloadStatus.SCHEDULED -> {
                        IconButton(onClick = onResume) {
                            Icon(Icons.Rounded.PlayArrow, "Start", tint = CrystalColors.CyanGlow)
                        }
                    }
                    DownloadStatus.FAILED -> {
                        IconButton(onClick = onResume) {
                            Icon(Icons.Rounded.Refresh, "Retry", tint = CrystalColors.AmberRetry)
                        }
                    }
                    DownloadStatus.COMPLETED -> {
                        IconButton(onClick = onOpenFile) {
                            Icon(Icons.Rounded.OpenInNew, "Open", tint = CrystalColors.EmeraldDone)
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            CrystalChunkMatrix(
                chunks = chunks,
                fallbackFraction = item.progressFraction,
                isCompleted = isCompleted
            )

            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val pct = (item.progressFraction * 100f).toInt().coerceIn(0, 100)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "$pct%",
                        color = glowColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (item.supportsRanges) "${chunks.size.coerceAtLeast(item.threadCount)} crystal threads" else "Single stream",
                        color = CrystalColors.TextMuted,
                        fontSize = 11.sp
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isCompleted) {
                        IconButton(onClick = onShareFile, modifier = Modifier.size(30.dp)) {
                            Icon(Icons.Rounded.Share, "Share", tint = CrystalColors.TextSecondary, modifier = Modifier.size(17.dp))
                        }
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Rounded.DeleteOutline, "Delete", tint = CrystalColors.TextSecondary, modifier = Modifier.size(18.dp))
                    }
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = CrystalColors.TextMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            AnimatedVisibility(visible = expanded && chunks.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .padding(top = 10.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.Black.copy(alpha = 0.28f))
                        .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(14.dp))
                        .padding(10.dp)
                ) {
                    Text(
                        text = "Thread Segment Inspector (${chunks.size} parts)",
                        color = CrystalColors.CyanGlow,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(6.dp))
                    chunks.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            pair.forEach { ch ->
                                val cPct = (ch.fraction * 100f).toInt()
                                val stateColor = when (ch.state) {
                                    ChunkState.DONE -> CrystalColors.EmeraldDone
                                    ChunkState.RETRYING -> CrystalColors.AmberRetry
                                    ChunkState.ERROR -> CrystalColors.RoseError
                                    else -> CrystalColors.TextSecondary
                                }
                                Row(
                                    modifier = Modifier.weight(1f),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "T${ch.index + 1}",
                                        color = CrystalColors.TextMuted,
                                        fontSize = 11.sp
                                    )
                                    Text(
                                        text = "$cPct% (${Formatters.formatBytes(ch.downloadedBytes)})",
                                        color = stateColor,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

private fun categoryIcon(category: FileCategory): ImageVector = when (category) {
    FileCategory.VIDEO -> Icons.Rounded.Movie
    FileCategory.AUDIO -> Icons.Rounded.MusicNote
    FileCategory.DOCS -> Icons.Rounded.Description
    FileCategory.APK -> Icons.Rounded.Android
    FileCategory.ARCHIVE -> Icons.Rounded.FolderZip
    FileCategory.IMAGE -> Icons.Rounded.Image
    else -> Icons.Rounded.InsertDriveFile
}

private fun openDownloadedFile(context: Context, item: DownloadEntity) {
    val uriStr = item.contentUri
    if (uriStr.isNullOrBlank()) {
        Toast.makeText(context, "Saved in ${item.destinationLabel}", Toast.LENGTH_SHORT).show()
        return
    }
    val uri = Uri.parse(uriStr)
    val intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, item.mimeType.ifBlank { "*/*" })
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching {
        context.startActivity(Intent.createChooser(intent, "Open ${item.fileName}"))
    }.onFailure {
        Toast.makeText(context, "No app found to open ${item.fileName}", Toast.LENGTH_SHORT).show()
    }
}

private fun shareDownload(context: Context, item: DownloadEntity) {
    val uriStr = item.contentUri
    val intent = if (!uriStr.isNullOrBlank()) {
        Intent(Intent.ACTION_SEND).apply {
            type = item.mimeType.ifBlank { "*/*" }
            putExtra(Intent.EXTRA_STREAM, Uri.parse(uriStr))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    } else {
        Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, item.url)
        }
    }
    runCatching {
        context.startActivity(Intent.createChooser(intent, "Share ${item.fileName}"))
    }
}
