package com.aistudio.newtube.downloads

import android.content.Context
import android.os.Environment
import androidx.work.Constraints
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.aistudio.newtube.data.local.DownloadDao
import com.aistudio.newtube.data.local.DownloadEntity
import com.aistudio.newtube.data.local.DownloadStatus
import com.aistudio.newtube.data.preferences.SettingsDataStore
import com.aistudio.newtube.domain.model.AudioStreamOption
import com.aistudio.newtube.domain.model.StreamDetails
import com.aistudio.newtube.domain.model.VideoStreamOption
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

class DownloadRepository(
    private val context: Context,
    private val downloadDao: DownloadDao,
    private val settingsDataStore: SettingsDataStore
) {
    private val workManager: WorkManager by lazy { WorkManager.getInstance(context) }

    val allDownloads: Flow<List<DownloadEntity>> = downloadDao.observeAll()
    val completedDownloads: Flow<List<DownloadEntity>> = downloadDao.observeCompleted()

    suspend fun enqueueDownload(
        details: StreamDetails,
        videoOption: VideoStreamOption?,
        audioOption: AudioStreamOption?,
        audioOnly: Boolean
    ): Result<String> = withContext(Dispatchers.IO) {
        if (details.isLive) {
            return@withContext Result.failure(IllegalStateException("Live streams cannot be downloaded."))
        }
        val videoUrl = if (audioOnly) null else videoOption?.url
        val audioUrl = when {
            audioOnly -> audioOption?.url
            videoOption?.isVideoOnly == true -> audioOption?.url
            else -> null
        }

        if (videoUrl.isNullOrBlank() && audioUrl.isNullOrBlank()) {
            return@withContext Result.failure(IllegalStateException("No downloadable non-DRM streams available."))
        }

        val id = "${details.videoId}_${if (audioOnly) "audio" else (videoOption?.resolution ?: "auto")}_${UUID.randomUUID().toString().take(6)}"
        val entity = DownloadEntity(
            id = id,
            videoId = details.videoId,
            videoWatchUrl = details.url,
            title = details.title,
            channelName = details.channelName,
            thumbnailUrl = details.thumbnailUrl,
            durationSeconds = details.durationSeconds,
            resolution = if (audioOnly) "Audio" else (videoOption?.resolution ?: "Default"),
            formatLabel = if (audioOnly) (audioOption?.formatName ?: "M4A") else (videoOption?.formatName ?: "MP4"),
            isAudioOnly = audioOnly,
            videoStreamUrl = videoUrl,
            audioStreamUrl = audioUrl,
            videoFilePath = null,
            audioFilePath = null,
            outputFilePath = null,
            status = DownloadStatus.QUEUED
        )
        downloadDao.upsert(entity)
        scheduleWorker(id)
        Result.success(id)
    }

    suspend fun pauseDownload(id: String) = withContext(Dispatchers.IO) {
        downloadDao.updateStatus(id, DownloadStatus.PAUSED, null)
        workManager.cancelUniqueWork(workName(id))
    }

    suspend fun resumeDownload(id: String) = withContext(Dispatchers.IO) {
        val item = downloadDao.getById(id) ?: return@withContext
        if (item.status == DownloadStatus.COMPLETED) return@withContext
        downloadDao.updateStatus(id, DownloadStatus.QUEUED, null)
        scheduleWorker(id)
    }

    suspend fun cancelAndDelete(id: String) = withContext(Dispatchers.IO) {
        downloadDao.updateStatus(id, DownloadStatus.CANCELLED, null)
        workManager.cancelUniqueWork(workName(id))
        val item = downloadDao.getById(id)
        if (item != null) {
            deleteAssociatedFiles(item)
        }
        cleanupPartFiles(id)
        downloadDao.deleteById(id)
    }

    fun getDownloadDirectory(): File {
        return File(
            context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS),
            "NewTube"
        ).apply { mkdirs() }
    }

    fun getUsedStorageBytes(): Long {
        val dir = getDownloadDirectory()
        return dir.listFiles()?.sumOf { it.length() } ?: 0L
    }

    private suspend fun scheduleWorker(id: String) {
        val settings = settingsDataStore.settings.first()
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(
                if (settings.wifiOnlyDownloads) NetworkType.UNMETERED else NetworkType.CONNECTED
            )
            .build()

        val request = OneTimeWorkRequestBuilder<DownloadWorker>()
            .setConstraints(constraints)
            .setInputData(Data.Builder().putString(DownloadWorker.KEY_DOWNLOAD_ID, id).build())
            .addTag("newtube_download")
            .build()

        workManager.enqueueUniqueWork(
            workName(id),
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    private fun deleteAssociatedFiles(item: DownloadEntity) {
        listOfNotNull(item.outputFilePath, item.videoFilePath, item.audioFilePath)
            .forEach { path -> runCatching { File(path).delete() } }
    }

    private fun cleanupPartFiles(id: String) {
        val dir = getDownloadDirectory()
        runCatching {
            File(dir, "${id}_video.part").delete()
            File(dir, "${id}_audio.part").delete()
        }
    }

    private fun workName(id: String) = "newtube_dl_$id"
}
