package com.velocity.app.engine

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import androidx.documentfile.provider.DocumentFile
import com.velocity.app.data.local.DownloadDao
import com.velocity.app.data.model.ChunkProgress
import com.velocity.app.data.model.ChunkState
import com.velocity.app.data.model.DownloadEntity
import com.velocity.app.data.model.DownloadStatus
import com.velocity.app.data.model.FileCategory
import com.velocity.app.util.Formatters
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.ConnectionPool
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.IOException
import java.io.RandomAccessFile
import java.net.URLDecoder
import java.nio.ByteBuffer
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicReferenceArray

class MultiPartDownloader(
    private val context: Context,
    private val downloadDao: DownloadDao
) {
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectionPool(ConnectionPool(32, 5, TimeUnit.MINUTES))
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(35, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val partsDir: File
        get() = File(context.filesDir, "velocity_parts").apply { mkdirs() }

    suspend fun download(
        downloadId: String,
        onProgressTick: (id: String, speedBytesPerSec: Long) -> Unit
    ) = withContext(Dispatchers.IO) {
        var entity = downloadDao.getById(downloadId) ?: return@withContext
        val headers = ChunkSerializer.decodeHeaders(entity.headersJson)
        val partFile = if (entity.tempPartPath.isNotBlank()) {
            File(entity.tempPartPath)
        } else {
            File(partsDir, "${entity.id}.part")
        }

        try {
            // Step 1: Probe metadata if unknown or chunks not yet initialized
            var chunks = ChunkSerializer.decodeChunks(entity.chunksJson)
            if (entity.totalBytes <= 0L || chunks.isEmpty() || !partFile.exists()) {
                entity = entity.copy(
                    status = DownloadStatus.FETCHING_META.name,
                    tempPartPath = partFile.absolutePath,
                    errorMessage = null
                )
                downloadDao.update(entity)

                val meta = probeMetadata(entity.url, headers)
                val resolvedName = Formatters.sanitizeFileName(
                    if (entity.fileName.isBlank() || entity.fileName == "download") {
                        meta.fileName ?: guessFileNameFromUrl(entity.url)
                    } else {
                        entity.fileName
                    }
                )
                val resolvedMime = meta.mimeType ?: entity.mimeType
                val category = FileCategory.classify(resolvedName, resolvedMime).name

                chunks = buildChunks(
                    totalBytes = meta.totalBytes,
                    supportsRanges = meta.supportsRanges,
                    requestedThreads = entity.threadCount
                )

                entity = entity.copy(
                    fileName = resolvedName,
                    mimeType = resolvedMime,
                    category = category,
                    totalBytes = meta.totalBytes,
                    downloadedBytes = 0L,
                    supportsRanges = meta.supportsRanges && meta.totalBytes > 256 * 1024L,
                    chunksJson = ChunkSerializer.encodeChunks(chunks),
                    tempPartPath = partFile.absolutePath,
                    status = DownloadStatus.DOWNLOADING.name
                )
                downloadDao.update(entity)
            } else {
                entity = entity.copy(
                    status = DownloadStatus.DOWNLOADING.name,
                    errorMessage = null
                )
                downloadDao.update(entity)
            }

            // Step 2: Run parallel chunk downloaders
            val stateArray = AtomicReferenceArray<ChunkProgress>(chunks.size)
            chunks.forEachIndexed { index, chunk ->
                val initialState = if (chunk.totalBytes > 0 && chunk.downloadedBytes >= chunk.totalBytes) {
                    ChunkState.DONE
                } else {
                    ChunkState.PENDING
                }
                stateArray.set(index, chunk.copy(state = initialState))
            }

            val completedFlag = AtomicBoolean(false)
            val totalWritten = AtomicLong(chunks.sumOf { it.downloadedBytes })

            coroutineScope {
                val tickerJob = launch {
                    var lastBytes = totalWritten.get()
                    var lastTime = System.currentTimeMillis()
                    var smoothedSpeed = 0.0

                    while (isActive && !completedFlag.get()) {
                        delay(350)
                        val now = System.currentTimeMillis()
                        val elapsedMs = (now - lastTime).coerceAtLeast(1L)
                        val currentBytes = totalWritten.get()
                        val deltaBytes = (currentBytes - lastBytes).coerceAtLeast(0L)
                        val instantSpeed = (deltaBytes * 1000.0) / elapsedMs
                        smoothedSpeed = if (smoothedSpeed == 0.0) {
                            instantSpeed
                        } else {
                            smoothedSpeed * 0.55 + instantSpeed * 0.45
                        }

                        lastBytes = currentBytes
                        lastTime = now

                        val speedLong = smoothedSpeed.toLong()
                        val remaining = if (entity.totalBytes > 0L) {
                            (entity.totalBytes - currentBytes).coerceAtLeast(0L)
                        } else -1L
                        val eta = if (remaining >= 0L && speedLong > 0L) {
                            remaining / speedLong
                        } else -1L

                        val snapshot = List(stateArray.length()) { idx -> stateArray.get(idx) }
                        val latest = downloadDao.getById(downloadId)
                        if (latest != null && latest.statusEnum == DownloadStatus.DOWNLOADING) {
                            downloadDao.update(
                                latest.copy(
                                    downloadedBytes = currentBytes,
                                    speedBytesPerSec = speedLong,
                                    etaSeconds = eta,
                                    chunksJson = ChunkSerializer.encodeChunks(snapshot)
                                )
                            )
                            onProgressTick(downloadId, speedLong)
                        }
                    }
                }

                try {
                    val jobs = (0 until stateArray.length()).map { idx ->
                        async(Dispatchers.IO) {
                            val chunk = stateArray.get(idx)
                            if (chunk.state == ChunkState.DONE) return@async
                            downloadChunkWithRetry(
                                url = entity.url,
                                headers = headers,
                                partFile = partFile,
                                index = idx,
                                initialChunk = chunk,
                                isRanged = entity.supportsRanges && chunk.endByte >= chunk.startByte,
                                stateArray = stateArray,
                                totalWritten = totalWritten
                            )
                        }
                    }
                    jobs.awaitAll()
                } finally {
                    completedFlag.set(true)
                    tickerJob.cancel()
                }
            }

            // Step 3: Finalize output to user destination (SAF or Downloads/Velocity)
            val finalSnapshot = List(stateArray.length()) { idx ->
                stateArray.get(idx).copy(state = ChunkState.DONE)
            }
            val finalBytes = totalWritten.get().let {
                if (entity.totalBytes > 0L) entity.totalBytes.coerceAtLeast(it) else it
            }

            val savedResult = saveFinalFile(
                partFile = partFile,
                fileName = entity.fileName,
                mimeType = entity.mimeType,
                destinationTreeUri = entity.destinationTreeUri
            )

            partFile.delete()

            val currentEntity = downloadDao.getById(downloadId) ?: entity
            downloadDao.update(
                currentEntity.copy(
                    downloadedBytes = finalBytes,
                    totalBytes = if (currentEntity.totalBytes <= 0L) finalBytes else currentEntity.totalBytes,
                    speedBytesPerSec = 0L,
                    etaSeconds = 0L,
                    chunksJson = ChunkSerializer.encodeChunks(finalSnapshot),
                    status = DownloadStatus.COMPLETED.name,
                    contentUri = savedResult.contentUri,
                    localPath = savedResult.localPath,
                    completedAt = System.currentTimeMillis(),
                    errorMessage = null
                )
            )
            onProgressTick(downloadId, 0L)
        } catch (ce: CancellationException) {
            // Preserve exact chunk progress when paused/cancelled
            val latest = downloadDao.getById(downloadId)
            if (latest != null && latest.statusEnum != DownloadStatus.COMPLETED) {
                val existingChunks = ChunkSerializer.decodeChunks(latest.chunksJson)
                val pausedChunks = existingChunks.map {
                    if (it.state == ChunkState.ACTIVE || it.state == ChunkState.RETRYING) {
                        it.copy(state = ChunkState.PENDING)
                    } else it
                }
                val newStatus = if (latest.statusEnum == DownloadStatus.QUEUED) {
                    DownloadStatus.QUEUED.name
                } else {
                    DownloadStatus.PAUSED.name
                }
                downloadDao.update(
                    latest.copy(
                        status = newStatus,
                        speedBytesPerSec = 0L,
                        etaSeconds = -1L,
                        chunksJson = ChunkSerializer.encodeChunks(pausedChunks)
                    )
                )
            }
            onProgressTick(downloadId, 0L)
            throw ce
        } catch (t: Throwable) {
            val latest = downloadDao.getById(downloadId)
            if (latest != null) {
                downloadDao.update(
                    latest.copy(
                        status = DownloadStatus.FAILED.name,
                        speedBytesPerSec = 0L,
                        etaSeconds = -1L,
                        errorMessage = t.message ?: "Download failed"
                    )
                )
            }
            onProgressTick(downloadId, 0L)
        }
    }

    private suspend fun downloadChunkWithRetry(
        url: String,
        headers: Map<String, String>,
        partFile: File,
        index: Int,
        initialChunk: ChunkProgress,
        isRanged: Boolean,
        stateArray: AtomicReferenceArray<ChunkProgress>,
        totalWritten: AtomicLong
    ) {
        var currentChunk = initialChunk
        var attempt = 0
        val maxAttempts = 4

        while (true) {
            try {
                stateArray.set(index, currentChunk.copy(state = ChunkState.ACTIVE))

                val reqBuilder = Request.Builder().url(url).get()
                applyHeaders(reqBuilder, headers)

                val resumeOffset = currentChunk.startByte + currentChunk.downloadedBytes
                if (isRanged) {
                    if (resumeOffset > currentChunk.endByte) {
                        stateArray.set(index, currentChunk.copy(state = ChunkState.DONE))
                        return
                    }
                    reqBuilder.header("Range", "bytes=$resumeOffset-${currentChunk.endByte}")
                }

                client.newCall(reqBuilder.build()).execute().use { response ->
                    if (!response.isSuccessful && response.code != 206) {
                        throw IOException("HTTP ${response.code}: ${response.message}")
                    }
                    val body = response.body ?: throw IOException("Empty response body")

                    // If ranged request unexpectedly returned 200 OK instead of 206, only chunk 0 proceeds from 0
                    val writeStart = if (isRanged && response.code == 206) {
                        resumeOffset
                    } else if (!isRanged) {
                        0L
                    } else {
                        if (index > 0) return
                        totalWritten.addAndGet(-currentChunk.downloadedBytes)
                        currentChunk = currentChunk.copy(downloadedBytes = 0L)
                        0L
                    }

                    RandomAccessFile(partFile, "rw").use { raf ->
                        val channel = raf.channel
                        val stream = body.byteStream()
                        val buffer = ByteArray(64 * 1024)
                        var filePos = writeStart

                        while (true) {
                            currentCoroutineContext().ensureActive()
                            val read = stream.read(buffer)
                            if (read == -1) break

                            val bb = ByteBuffer.wrap(buffer, 0, read)
                            while (bb.hasRemaining()) {
                                filePos += channel.write(bb, filePos)
                            }

                            currentChunk = currentChunk.copy(
                                downloadedBytes = currentChunk.downloadedBytes + read,
                                state = ChunkState.ACTIVE
                            )
                            stateArray.set(index, currentChunk)
                            totalWritten.addAndGet(read.toLong())
                        }
                    }
                }

                stateArray.set(index, currentChunk.copy(state = ChunkState.DONE))
                return
            } catch (ce: CancellationException) {
                throw ce
            } catch (ioe: IOException) {
                attempt++
                if (attempt >= maxAttempts) {
                    stateArray.set(index, currentChunk.copy(state = ChunkState.ERROR))
                    throw ioe
                }
                stateArray.set(index, currentChunk.copy(state = ChunkState.RETRYING))
                delay(attempt * 1200L)
            }
        }
    }

    private data class ProbeResult(
        val totalBytes: Long,
        val supportsRanges: Boolean,
        val fileName: String?,
        val mimeType: String?
    )

    private fun probeMetadata(url: String, headers: Map<String, String>): ProbeResult {
        // First try HEAD
        runCatching {
            val req = Request.Builder().url(url).head()
            applyHeaders(req, headers)
            client.newCall(req.build()).execute().use { resp ->
                if (resp.isSuccessful) {
                    val length = resp.header("Content-Length")?.toLongOrNull() ?: -1L
                    val acceptRanges = resp.header("Accept-Ranges")?.contains("bytes", ignoreCase = true) == true
                    val dispName = parseContentDisposition(resp.header("Content-Disposition"))
                    val mime = resp.header("Content-Type")?.substringBefore(';')?.trim()
                    if (length > 0L) {
                        return ProbeResult(length, acceptRanges, dispName, mime)
                    }
                }
            }
        }

        // Fallback: GET with Range: bytes=0-0
        return runCatching {
            val req = Request.Builder().url(url).get().header("Range", "bytes=0-0")
            applyHeaders(req, headers)
            client.newCall(req.build()).execute().use { resp ->
                val dispName = parseContentDisposition(resp.header("Content-Disposition"))
                val mime = resp.header("Content-Type")?.substringBefore(';')?.trim()
                if (resp.code == 206) {
                    val contentRange = resp.header("Content-Range")
                    val total = contentRange?.substringAfterLast('/')?.toLongOrNull() ?: -1L
                    ProbeResult(total, total > 0L, dispName, mime)
                } else {
                    val length = resp.header("Content-Length")?.toLongOrNull() ?: -1L
                    ProbeResult(length, false, dispName, mime)
                }
            }
        }.getOrDefault(ProbeResult(-1L, false, null, null))
    }

    private fun buildChunks(
        totalBytes: Long,
        supportsRanges: Boolean,
        requestedThreads: Int
    ): List<ChunkProgress> {
        if (!supportsRanges || totalBytes <= 256 * 1024L || requestedThreads <= 1) {
            return listOf(
                ChunkProgress(
                    index = 0,
                    startByte = 0L,
                    endByte = if (totalBytes > 0L) totalBytes - 1L else -1L
                )
            )
        }
        val count = requestedThreads.coerceIn(2, 16)
        val chunkSize = totalBytes / count
        return List(count) { idx ->
            val start = idx * chunkSize
            val end = if (idx == count - 1) totalBytes - 1L else ((idx + 1) * chunkSize - 1L)
            ChunkProgress(index = idx, startByte = start, endByte = end)
        }
    }

    private fun applyHeaders(builder: Request.Builder, headers: Map<String, String>) {
        var hasUa = false
        headers.forEach { (k, v) ->
            if (k.equals("User-Agent", ignoreCase = true)) hasUa = true
            if (k.isNotBlank() && v.isNotBlank() && !k.equals("Range", ignoreCase = true)) {
                builder.header(k, v)
            }
        }
        if (!hasUa) {
            builder.header(
                "User-Agent",
                "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
            )
        }
    }

    private fun parseContentDisposition(header: String?): String? {
        if (header.isNullOrBlank()) return null
        val utf8Match = Regex("filename\\*=UTF-8''([^;]+)", RegexOption.IGNORE_CASE).find(header)
        if (utf8Match != null) {
            return runCatching { URLDecoder.decode(utf8Match.groupValues[1], "UTF-8") }.getOrNull()
        }
        val plainMatch = Regex("filename=\"?([^\";]+)\"?", RegexOption.IGNORE_CASE).find(header)
        return plainMatch?.groupValues?.getOrNull(1)?.trim()
    }

    private fun guessFileNameFromUrl(url: String): String {
        val path = Uri.parse(url).lastPathSegment
        return if (!path.isNullOrBlank()) {
            runCatching { URLDecoder.decode(path, "UTF-8") }.getOrDefault(path)
        } else {
            "velocity_${System.currentTimeMillis()}.bin"
        }
    }

    private data class SavedFileResult(val contentUri: String?, val localPath: String?)

    private fun saveFinalFile(
        partFile: File,
        fileName: String,
        mimeType: String,
        destinationTreeUri: String?
    ): SavedFileResult {
        // 1. User-selected SAF folder
        if (!destinationTreeUri.isNullOrBlank()) {
            val treeUri = Uri.parse(destinationTreeUri)
            val treeDoc = DocumentFile.fromTreeUri(context, treeUri)
            if (treeDoc != null && treeDoc.canWrite()) {
                val created = treeDoc.createFile(mimeType.ifBlank { "application/octet-stream" }, fileName)
                if (created != null) {
                    context.contentResolver.openOutputStream(created.uri)?.use { out ->
                        partFile.inputStream().use { input -> input.copyTo(out, 64 * 1024) }
                    }
                    return SavedFileResult(created.uri.toString(), null)
                }
            }
        }

        // 2. MediaStore.Downloads on Android 10+ (API 29+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, mimeType.ifBlank { "application/octet-stream" })
                put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/Velocity")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val itemUri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            if (itemUri != null) {
                resolver.openOutputStream(itemUri)?.use { out ->
                    partFile.inputStream().use { input -> input.copyTo(out, 64 * 1024) }
                }
                values.clear()
                values.put(MediaStore.Downloads.IS_PENDING, 0)
                resolver.update(itemUri, values, null, null)
                return SavedFileResult(itemUri.toString(), null)
            }
        }

        // 3. Fallback public Downloads/Velocity or app external dir
        val legacyDir = File(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
            "Velocity"
        ).apply { mkdirs() }
        val targetFile = uniqueTargetFile(legacyDir, fileName)
        partFile.inputStream().use { input ->
            targetFile.outputStream().use { out -> input.copyTo(out, 64 * 1024) }
        }
        val providerUri = runCatching {
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", targetFile).toString()
        }.getOrNull()
        return SavedFileResult(providerUri, targetFile.absolutePath)
    }

    private fun uniqueTargetFile(dir: File, name: String): File {
        var candidate = File(dir, name)
        if (!candidate.exists()) return candidate
        val base = name.substringBeforeLast('.', name)
        val ext = name.substringAfterLast('.', "")
        var idx = 1
        while (candidate.exists()) {
            val nextName = if (ext.isNotEmpty()) "${base}_($idx).$ext" else "${base}_($idx)"
            candidate = File(dir, nextName)
            idx++
        }
        return candidate
    }
}
