package com.aistudio.newtube

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.aistudio.newtube.data.extractor.CodecCompatibility
import com.aistudio.newtube.data.extractor.YouTubeRepository
import com.aistudio.newtube.data.local.NewTubeDatabase
import com.aistudio.newtube.data.local.PlaylistEntity
import com.aistudio.newtube.data.local.PlaylistVideoEntity
import com.aistudio.newtube.data.local.SubscriptionEntity
import com.aistudio.newtube.data.local.WatchHistoryEntity
import com.aistudio.newtube.data.preferences.SettingsDataStore
import com.aistudio.newtube.domain.model.ThemeMode
import com.aistudio.newtube.ui.utils.Formatters
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class NewTubeUnitTests {

    private lateinit var context: Context
    private lateinit var database: NewTubeDatabase

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, NewTubeDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun teardown() {
        database.close()
    }

    @Test
    fun `formatters output expected human readable values`() {
        assertEquals("1:05", Formatters.formatDuration(65))
        assertEquals("1:01:05", Formatters.formatDuration(3665))
        assertEquals("1.5M views", Formatters.formatViews(1_500_000))
        assertEquals("2.4K views", Formatters.formatViews(2_400))
        assertEquals("1.25M subscribers", Formatters.formatSubscribers(1_250_000))
        assertEquals("2.0 MB", Formatters.formatFileSize(2L * 1024L * 1024L))
        assertEquals("1m 30s left", Formatters.formatEta(90))
    }

    @Test
    fun `youtube repository extracts video IDs from watch short and shorts URLs`() {
        assertEquals(
            "dQw4w9WgXcQ",
            YouTubeRepository.extractVideoId("https://www.youtube.com/watch?v=dQw4w9WgXcQ")
        )
        assertEquals(
            "dQw4w9WgXcQ",
            YouTubeRepository.extractVideoId("https://youtu.be/dQw4w9WgXcQ?t=42")
        )
        assertEquals(
            "abc123XYZ99",
            YouTubeRepository.extractVideoId("https://youtube.com/shorts/abc123XYZ99")
        )
        assertEquals(
            "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
            YouTubeRepository.normalizeVideoUrl("dQw4w9WgXcQ")
        )
    }

    @Test
    fun `codec compatibility normalizes standard codecs`() {
        assertEquals("video/avc", CodecCompatibility.normalizeMimeType("avc1.64002a", "video/mp4"))
        assertEquals("video/x-vnd.on2.vp9", CodecCompatibility.normalizeMimeType("vp09.00.41.08", "video/webm"))
        assertEquals("video/hevc", CodecCompatibility.normalizeMimeType("hev1.1.6.L120", "video/mp4"))
        assertEquals("video/av01", CodecCompatibility.normalizeMimeType("av01.0.08M.08", "video/mp4"))
    }

    @Test
    fun `room database persists watch history playlists and subscriptions`() = runBlocking {
        database.ensureSystemPlaylists()
        val playlists = database.playlistDao().observePlaylists().first()
        assertTrue(playlists.any { it.systemKey == PlaylistEntity.KEY_WATCH_LATER })
        assertTrue(playlists.any { it.systemKey == PlaylistEntity.KEY_LIKED_VIDEOS })

        val watchLaterId = playlists.first { it.systemKey == PlaylistEntity.KEY_WATCH_LATER }.id
        database.playlistDao().upsertVideo(
            PlaylistVideoEntity(
                playlistId = watchLaterId,
                videoId = "vid_1",
                url = "https://www.youtube.com/watch?v=vid_1",
                title = "Sample Video",
                channelName = "Sample Channel",
                channelId = "ch_1",
                channelUrl = "https://www.youtube.com/channel/ch_1",
                thumbnailUrl = "",
                durationSeconds = 120,
                viewCount = 500,
                uploadDateText = "Today",
                position = 0
            )
        )
        val savedVideos = database.playlistDao().observePlaylistVideos(watchLaterId).first()
        assertEquals(1, savedVideos.size)
        assertEquals("vid_1", savedVideos.first().videoId)

        database.watchHistoryDao().upsert(
            WatchHistoryEntity(
                videoId = "vid_1",
                url = "https://www.youtube.com/watch?v=vid_1",
                title = "Sample Video",
                channelName = "Sample Channel",
                channelId = "ch_1",
                channelUrl = "https://www.youtube.com/channel/ch_1",
                channelAvatarUrl = "",
                thumbnailUrl = "",
                durationSeconds = 120,
                viewCount = 500,
                uploadDateText = "Today",
                watchedPositionMs = 45_000L,
                totalDurationMs = 120_000L,
                lastWatchedAt = System.currentTimeMillis()
            )
        )
        val history = database.watchHistoryDao().observeAll().first()
        assertEquals(45_000L, history.first().watchedPositionMs)

        database.subscriptionDao().upsert(
            SubscriptionEntity(
                channelId = "ch_1",
                channelName = "Sample Channel",
                channelUrl = "https://www.youtube.com/channel/ch_1",
                avatarUrl = "",
                subscriberCount = 1000
            )
        )
        assertTrue(database.subscriptionDao().isSubscribed("ch_1"))
        database.subscriptionDao().delete("ch_1")
        assertFalse(database.subscriptionDao().isSubscribed("ch_1"))
    }

    @Test
    fun `settings datastore updates and resets preferences`() = runBlocking {
        val store = SettingsDataStore(context)
        store.setThemeMode(ThemeMode.LIGHT)
        store.setDefaultQualityHeight(1080)
        store.setWifiOnlyDownloads(true)

        val updated = store.settings.first()
        assertEquals(ThemeMode.LIGHT, updated.themeMode)
        assertEquals(1080, updated.defaultQualityHeight)
        assertTrue(updated.wifiOnlyDownloads)

        store.resetAll()
        val reset = store.settings.first()
        assertEquals(ThemeMode.DARK, reset.themeMode)
        assertEquals(720, reset.defaultQualityHeight)
        assertFalse(reset.wifiOnlyDownloads)
    }

    @Test
    fun `application name string resource matches NewTube`() {
        assertEquals("NewTube", context.getString(R.string.app_name))
    }
}
