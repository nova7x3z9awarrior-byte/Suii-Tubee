package com.aistudio.newtube.downloads

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Environment
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import com.aistudio.newtube.NewTubeApplication
import com.aistudio.newtube.R
import com.aistudio.newtube.data.local.DownloadEntity
import com.aistudio.newtube.data.local.DownloadStatus
import com.aistudio.newtube.data.local.ErrorLogEntity
import com.aistudio.newtube.data.network.OkHttpDownloader
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream

class DownloadWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val downloadId = inputData.getString(KEY_DOWNLOAD_ID) ?: return@withContext Result.failure()
        val container = (applicationContext as NewTubeApplication).appContainer
        val dao = container.database.downloadDao()
        val errorDao = container.database.errorLogDao()
        val client = container.downloader.okHttpClient

        val record = dao.getById(downloadId) ?: return@withContext Result.failure()
        if (record.status == DownloadStatus.CANCELLED || record.status == DownloadStatus.PAUSED) {
            return@withContext Result.success()
        }

        ensureNotificationChannel()
        runCatching { setForeground(createForegroundInfo(record.title, 0)) }

        dao.updateStatus(downloadId, DownloadStatus.DOWNLOADING, null)

        val downloadDir = File(
            applicationContext.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS),
            "NewTube"
        ).apply { mkdirs() }

        val safeName = record.title.replace(Regex("[^a-zA-Z0-9._-]"), "_").take(40)
            .ifBlank { record.videoId }

        try {
            val videoPart = if (!record.isAudioOnly && !record.videoStreamUrl.isNullOrBlank()) {
                File(downloadDir, "${record.id}_video.part")
            } else null

            val audioPart = if (!record.audioStreamUrl.isNullOrBlank()) {
                File(downloadDir, "${record.id}_audio.part")
            } else null

            if (videoPart == null && audioPart == null) {
                dao.updateStatus(downloadId, DownloadStatus.FAILED, "No downloadable stream URL available.")
                return@withContext Result.failure()
            }

            val videoExpected = videoPart?.let { probeContentLength(client, record.videoStreamUrl!!) } ?: 0L
            val audioExpected = audioPart?.let { probeContentLength(client, record.audioStreamUrl!!) } ?: 0L
            val combinedTotal = (videoExpected + audioExpected).coerceAtLeast(0L)

            var videoDownloadedSoFar = 0L
            if (videoPart != null) {
                videoDownloadedSoFar = downloadFileWithResume(
                    client = client,
                    url = record.videoStreamUrl!!,
                    partFile = videoPart,
                    alreadyCompletedBytes = 0L,
                    combinedTotalBytes = combinedTotal,
                    record = record,
                    dao = dao
                )
            }

            if (audioPart != null) {
                downloadFileWithResume(
                    client = client,
                    url = record.audioStreamUrl!!,
                    partFile = audioPart,
                    alreadyCompletedBytes = videoDownloadedSoFar,
                    combinedTotalBytes = combinedTotal,
                    record = record,
                    dao = dao
                )
            }

            // Finalize files only after all transfers complete cleanly
            val extVideo = if (record.formatLabel.contains("WEBM", ignoreCase = true)) "webm" else "mp4"
            val extAudio = if (record.formatLabel.contains("WEBM", ignoreCase = true) ||
                record.formatLabel.contains("OPUS", ignoreCase = true)
            ) "webm" else "m4a"

            var finalVideoFile: File? = null
            var finalAudioFile: File? = null
            var finalOutputFile: File? = null

            if (videoPart != null && audioPart != null) {
                val mergedMp4 = File(downloadDir, "${safeName}_${record.resolution}_${record.id.take(6)}.mp4")
                val muxed = MediaMuxerHelper.muxVideoAndAudio(videoPart, audioPart, mergedMp4)
                if (muxed && mergedMp4.exists() && mergedMp4.length() > 0L) {
                    videoPart.delete()
                    audioPart.delete()
                    finalOutputFile = mergedMp4
                } else {
                    val vDest = File(downloadDir, "${safeName}_${record.id.take(6)}.$extVideo")
                    val aDest = File(downloadDir, "${safeName}_${record.id.take(6)}.$extAudio")
                    videoPart.renameTo(vDest)
                    audioPart.renameTo(aDest)
                    finalVideoFile = vDest
                    finalAudioFile = aDest
                }
            } else if (videoPart != null) {
                val vDest = File(downloadDir, "${safeName}_${record.resolution}_${record.id.take(6)}.$extVideo")
                videoPart.renameTo(vDest)
                finalOutputFile = vDest
                finalVideoFile = vDest
            } else if (audioPart != null) {
                val aDest = File(downloadDir, "${safeName}_audio_${record.id.take(6)}.$extAudio")
                audioPart.renameTo(aDest)
                finalOutputFile = aDest
                finalAudioFile = aDest
            }

            val finalSize = (finalOutputFile?.length() ?: 0L) +
                if (finalOutputFile == null) ((finalVideoFile?.length() ?: 0L) + (finalAudioFile?.length() ?: 0L)) else 0L

            dao.upsert(
                record.copy(
                    videoFilePath = finalVideoFile?.absolutePath,
                    audioFilePath = finalAudioFile?.absolutePath,
                    outputFilePath = finalOutputFile?.absolutePath,
                    downloadedBytes = finalSize,
                    totalBytes = finalSize,
                    speedBytesPerSec = 0L,
                    etaSeconds = 0L,
                    status = DownloadStatus.COMPLETED,
                    errorMessage = null,
                    completedAt = System.currentTimeMillis()
                )
            )

            Result.success()
        } catch (ce: CancellationException) {
            val latest = dao.getById(downloadId)
            if (latest != null && latest.status == DownloadStatus.DOWNLOADING) {
                dao.updateStatus(downloadId, DownloadStatus.PAUSED, null)
            }
            throw ce
        } catch (t: Throwable) {
            dao.updateStatus(
                downloadId,
                DownloadStatus.FAILED,
                t.message ?: "Download interrupted"
            )
            errorDao.insert(
                ErrorLogEntity(
                    tag = "DownloadWorker:${record.videoId}",
                    message = t.message ?: t.javaClass.simpleName,
                    details = t.stackTraceToString().take(1500)
                )
            )
            Result.failure()
        }
    }

    private fun probeContentLength(client: okhttp3.OkHttpClient, url: String): Long {
        return runCatching {
            val req = Request.Builder()
                .url(url)
                .head()
                .header("User-Agent", OkHttpDownloader.USER_AGENT)
                .build()
            client.newCall(req).execute().use { resp ->
                resp.header("Content-Length")?.toLongOrNull() ?: 0L
            }
        }.getOrDefault(0L)
    }

    private suspend fun downloadFileWithResume(
        client: okhttp3.OkHttpClient,
        url: String,
        partFile: File,
        alreadyCompletedBytes: Long,
        combinedTotalBytes: Long,
        record: DownloadEntity,
        dao: com.aistudio.newtube.data.local.DownloadDao
    ): Long {
        val existingBytes = if (partFile.exists()) partFile.length() else 0L
        val reqBuilder = Request.Builder()
            .url(url)
            .header("User-Agent", OkHttpDownloader.USER_AGENT)
        if (existingBytes > 0L) {
            reqBuilder.header("Range", "bytes=$existingBytes-")
        }

        val response = client.newCall(reqBuilder.build()).execute()
        response.use { resp ->
            // If server doesn't support Range and returns 200 instead of 206, restart from 0
            val appendMode = resp.code == 206 && existingBytes > 0L
            if (!resp.isSuccessful && resp.code != 416) {
                throw IllegalStateException("HTTP ${resp.code}: ${resp.message}")
            }
            if (resp.code == 416) {
                return existingBytes
            }

            val body = resp.body ?: throw IllegalStateException("Empty download response")
            val responseLength = body.contentLength().coerceAtLeast(0L)
            val fileTotal = if (appendMode) existingBytes + responseLength else responseLength
            val effectiveTotal = if (combinedTotalBytes > 0L) combinedTotalBytes else (alreadyCompletedBytes + fileTotal)

            var currentFileBytes = if (appendMode) existingBytes else 0L
            val buffer = ByteArray(16 * 1024)
            var lastReportTime = System.currentTimeMillis()
            var bytesSinceLastReport = 0L

            body.byteStream().use { input ->
                FileOutputStream(partFile, appendMode).use { output ->
                    while (true) {
                        if (isStopped) throw CancellationException("WorkManager stopped download")
                        val latestStatus = dao.getById(record.id)?.status
                        if (latestStatus == DownloadStatus.PAUSED || latestStatus == DownloadStatus.CANCELLED) {
                            throw CancellationException("User paused or cancelled")
                        }

                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        currentFileBytes += read
                        bytesSinceLastReport += read

                        val now = System.currentTimeMillis()
                        val elapsedMs = now - lastReportTime
                        if (elapsedMs >= 500L) {
                            val speed = (bytesSinceLastReport * 1000L) / elapsedMs.coerceAtLeast(1L)
                            val totalDone = alreadyCompletedBytes + currentFileBytes
                            val remaining = (effectiveTotal - totalDone).coerceAtLeast(0L)
                            val eta = if (speed > 0L && effectiveTotal > 0L) remaining / speed else -1L
                            dao.updateProgress(
                                id = record.id,
                                downloadedBytes = totalDone,
                                totalBytes = effectiveTotal,
                                speed = speed,
                                eta = eta,
                                status = DownloadStatus.DOWNLOADING
                            )
                            val pct = if (effectiveTotal > 0L) ((totalDone * 100) / effectiveTotal).toInt() else 0
                            runCatching { setForeground(createForegroundInfo(record.title, pct)) }
                            lastReportTime = now
                            bytesSinceLastReport = 0L
                        }
                    }
                    output.flush()
                }
            }
            return currentFileBytes
        }
    }

    private fun createForegroundInfo(title: String, progressPercent: Int): ForegroundInfo {
        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle(applicationContext.getString(R.string.download_in_progress, title))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setProgress(100, progressPercent.coerceIn(0, 100), progressPercent <= 0)
            .build()

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ForegroundInfo(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            ForegroundInfo(NOTIFICATION_ID, notification)
        }
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = applicationContext.getSystemService(NotificationManager::class.java)
            val channel = NotificationChannel(
                CHANNEL_ID,
                applicationContext.getString(R.string.download_notification_channel_name),
                NotificationManager.IMPORTANCE_LOW
            )
            nm.createNotificationChannel(channel)
        }
    }

    companion object {
        const val KEY_DOWNLOAD_ID = "download_id"
        private const val CHANNEL_ID = "newtube_downloads_channel"
        private const val NOTIFICATION_ID = 4021
    }
}
