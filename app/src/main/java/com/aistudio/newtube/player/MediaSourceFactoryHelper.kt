package com.aistudio.newtube.player

import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.dash.DashMediaSource
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.source.MergingMediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.exoplayer.source.SingleSampleMediaSource
import com.aistudio.newtube.data.local.DownloadEntity
import com.aistudio.newtube.data.network.OkHttpDownloader
import com.aistudio.newtube.domain.model.AudioStreamOption
import com.aistudio.newtube.domain.model.StreamDetails
import com.aistudio.newtube.domain.model.SubtitleOption
import com.aistudio.newtube.domain.model.VideoStreamOption
import okhttp3.OkHttpClient
import java.io.File

@OptIn(UnstableApi::class)
class MediaSourceFactoryHelper(
    private val context: Context,
    private val okHttpClient: OkHttpClient
) {
    private val httpFactory: OkHttpDataSource.Factory
        get() = OkHttpDataSource.Factory(okHttpClient)
            .setUserAgent(OkHttpDownloader.USER_AGENT)

    private val localAndHttpFactory: DefaultDataSource.Factory
        get() = DefaultDataSource.Factory(context, httpFactory)

    fun buildOfflineMediaSource(download: DownloadEntity): MediaSource? {
        val outputPath = download.outputFilePath
        if (!outputPath.isNullOrBlank() && File(outputPath).exists()) {
            val item = MediaItem.Builder()
                .setUri(Uri.fromFile(File(outputPath)))
                .setMediaId(download.videoId)
                .build()
            return ProgressiveMediaSource.Factory(localAndHttpFactory).createMediaSource(item)
        }

        val vPath = download.videoFilePath
        val aPath = download.audioFilePath
        val vExists = !vPath.isNullOrBlank() && File(vPath).exists()
        val aExists = !aPath.isNullOrBlank() && File(aPath).exists()

        return when {
            vExists && aExists -> {
                val videoSrc = ProgressiveMediaSource.Factory(localAndHttpFactory)
                    .createMediaSource(MediaItem.fromUri(Uri.fromFile(File(vPath!!))))
                val audioSrc = ProgressiveMediaSource.Factory(localAndHttpFactory)
                    .createMediaSource(MediaItem.fromUri(Uri.fromFile(File(aPath!!))))
                MergingMediaSource(true, videoSrc, audioSrc)
            }
            aExists -> {
                ProgressiveMediaSource.Factory(localAndHttpFactory)
                    .createMediaSource(MediaItem.fromUri(Uri.fromFile(File(aPath!!))))
            }
            vExists -> {
                ProgressiveMediaSource.Factory(localAndHttpFactory)
                    .createMediaSource(MediaItem.fromUri(Uri.fromFile(File(vPath!!))))
            }
            else -> null
        }
    }

    fun buildOnlineMediaSource(
        details: StreamDetails,
        selectedVideo: VideoStreamOption?,
        selectedAudio: AudioStreamOption?,
        selectedSubtitle: SubtitleOption?,
        audioOnly: Boolean
    ): MediaSource? {
        val subtitleSource = selectedSubtitle?.let { sub ->
            val mime = when {
                sub.mimeType.contains("ttml", ignoreCase = true) -> MimeTypes.APPLICATION_TTML
                else -> MimeTypes.TEXT_VTT
            }
            val subConfig = MediaItem.SubtitleConfiguration.Builder(Uri.parse(sub.url))
                .setMimeType(mime)
                .setLanguage(sub.languageCode)
                .setLabel(sub.displayName)
                .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
                .build()
            SingleSampleMediaSource.Factory(httpFactory)
                .createMediaSource(subConfig, C.TIME_UNSET)
        }

        val primarySource: MediaSource? = when {
            audioOnly && selectedAudio != null -> {
                ProgressiveMediaSource.Factory(httpFactory)
                    .createMediaSource(MediaItem.fromUri(selectedAudio.url))
            }
            details.isLive && !details.hlsManifestUrl.isNullOrBlank() -> {
                HlsMediaSource.Factory(httpFactory)
                    .createMediaSource(MediaItem.fromUri(details.hlsManifestUrl))
            }
            selectedVideo != null && !selectedVideo.isVideoOnly -> {
                ProgressiveMediaSource.Factory(httpFactory)
                    .createMediaSource(MediaItem.fromUri(selectedVideo.url))
            }
            selectedVideo != null && selectedVideo.isVideoOnly && selectedAudio != null -> {
                val videoSrc = ProgressiveMediaSource.Factory(httpFactory)
                    .createMediaSource(MediaItem.fromUri(selectedVideo.url))
                val audioSrc = ProgressiveMediaSource.Factory(httpFactory)
                    .createMediaSource(MediaItem.fromUri(selectedAudio.url))
                MergingMediaSource(true, videoSrc, audioSrc)
            }
            !details.hlsManifestUrl.isNullOrBlank() -> {
                HlsMediaSource.Factory(httpFactory)
                    .createMediaSource(MediaItem.fromUri(details.hlsManifestUrl))
            }
            !details.dashManifestUrl.isNullOrBlank() -> {
                DashMediaSource.Factory(httpFactory)
                    .createMediaSource(MediaItem.fromUri(details.dashManifestUrl))
            }
            selectedAudio != null -> {
                ProgressiveMediaSource.Factory(httpFactory)
                    .createMediaSource(MediaItem.fromUri(selectedAudio.url))
            }
            else -> null
        }

        return when {
            primarySource == null -> null
            subtitleSource != null -> MergingMediaSource(primarySource, subtitleSource)
            else -> primarySource
        }
    }
}
