package com.velocity.app.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

enum class DownloadStatus {
    QUEUED,
    SCHEDULED,
    FETCHING_META,
    DOWNLOADING,
    PAUSED,
    COMPLETED,
    FAILED
}

enum class ChunkState {
    PENDING,
    ACTIVE,
    RETRYING,
    DONE,
    ERROR
}

enum class FileCategory(val label: String) {
    ALL("All"),
    VIDEO("Video"),
    AUDIO("Audio"),
    DOCS("Docs"),
    APK("APKs"),
    ARCHIVE("Archives"),
    IMAGE("Images"),
    OTHER("Other");

    companion object {
        fun classify(fileName: String, mimeType: String?): FileCategory {
            val ext = fileName.substringAfterLast('.', "").lowercase()
            val mime = mimeType?.lowercase().orEmpty()
            return when {
                mime.startsWith("video/") || ext in setOf("mp4", "mkv", "webm", "avi", "mov", "flv", "3gp", "ts", "m4v") -> VIDEO
                mime.startsWith("audio/") || ext in setOf("mp3", "m4a", "aac", "flac", "ogg", "wav", "opus") -> AUDIO
                ext == "apk" || ext == "apks" || ext == "xapk" || mime == "application/vnd.android.package-archive" -> APK
                mime.startsWith("image/") || ext in setOf("jpg", "jpeg", "png", "webp", "gif", "svg", "heic", "bmp") -> IMAGE
                ext in setOf("zip", "rar", "7z", "tar", "gz", "bz2", "xz", "iso") ||
                    mime.contains("zip") || mime.contains("rar") || mime.contains("compressed") -> ARCHIVE
                mime.startsWith("text/") || mime.contains("pdf") || mime.contains("document") ||
                    ext in setOf("pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt", "csv", "epub", "md") -> DOCS
                else -> OTHER
            }
        }
    }
}

data class ChunkProgress(
    val index: Int,
    val startByte: Long,
    val endByte: Long,
    val downloadedBytes: Long = 0L,
    val state: ChunkState = ChunkState.PENDING
) {
    val totalBytes: Long
        get() = if (endByte >= startByte) (endByte - startByte + 1L) else 0L

    val fraction: Float
        get() = if (totalBytes > 0L) (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
}

@Entity(tableName = "downloads")
data class DownloadEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val url: String,
    val fileName: String,
    val mimeType: String = "application/octet-stream",
    val category: String = FileCategory.OTHER.name,
    val totalBytes: Long = -1L,
    val downloadedBytes: Long = 0L,
    val supportsRanges: Boolean = false,
    val threadCount: Int = 16,
    val status: String = DownloadStatus.QUEUED.name,
    val speedBytesPerSec: Long = 0L,
    val etaSeconds: Long = -1L,
    val chunksJson: String = "[]",
    val destinationTreeUri: String? = null,
    val destinationLabel: String = "Downloads/Velocity",
    val tempPartPath: String = "",
    val contentUri: String? = null,
    val localPath: String? = null,
    val scheduledAtMillis: Long? = null,
    val wifiOnly: Boolean = false,
    val headersJson: String = "{}",
    val errorMessage: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val completedAt: Long? = null
) {
    val statusEnum: DownloadStatus
        get() = runCatching { DownloadStatus.valueOf(status) }.getOrDefault(DownloadStatus.QUEUED)

    val categoryEnum: FileCategory
        get() = runCatching { FileCategory.valueOf(category) }.getOrDefault(FileCategory.OTHER)

    val progressFraction: Float
        get() = when {
            statusEnum == DownloadStatus.COMPLETED -> 1f
            totalBytes > 0L -> (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
            else -> 0f
        }
}

@Entity(tableName = "bookmarks")
data class BookmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val url: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "history")
data class HistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val url: String,
    val visitedAt: Long = System.currentTimeMillis()
)

data class SniffedMedia(
    val url: String,
    val title: String,
    val mimeType: String,
    val fileSizeBytes: Long = -1L,
    val sourcePageUrl: String = "",
    val headers: Map<String, String> = emptyMap(),
    val detectedAt: Long = System.currentTimeMillis()
)

data class BrowserTab(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "Google",
    val url: String = "https://www.google.com",
    val isIncognito: Boolean = false,
    val isDesktopMode: Boolean = false,
    val progress: Int = 0,
    val isLoading: Boolean = false,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val blockedTrackersCount: Int = 0
)

data class PendingDownloadRequest(
    val url: String,
    val suggestedFileName: String,
    val mimeType: String = "application/octet-stream",
    val totalBytes: Long = -1L,
    val headers: Map<String, String> = emptyMap(),
    val sourceLabel: String = "Browser"
)
