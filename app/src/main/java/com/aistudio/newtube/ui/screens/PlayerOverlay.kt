package com.aistudio.newtube.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.media.AudioManager
import android.os.Build
import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.QueueMusic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.BrightnessHigh
import androidx.compose.material.icons.outlined.ClosedCaption
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Comment
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Forward10
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.FullscreenExit
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.PictureInPictureAlt
import androidx.compose.material.icons.outlined.PlaylistAdd
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Replay10
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Subtitles
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material.icons.outlined.WatchLater
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.aistudio.newtube.domain.model.VideoItem
import com.aistudio.newtube.player.PlaybackManager
import com.aistudio.newtube.player.PlayerUiState
import com.aistudio.newtube.ui.components.VideoCard
import com.aistudio.newtube.ui.utils.Formatters
import com.aistudio.newtube.ui.viewmodels.CommentsUiState
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@Composable
fun MiniPlayerBar(
    state: PlayerUiState,
    onExpand: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val video = state.activeVideo ?: return
    val progress = if (state.durationMs > 0L) {
        (state.currentPositionMs.toFloat() / state.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onExpand)
            .testTag("mini_player_bar"),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 6.dp
    ) {
        Column {
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth().height(2.dp),
                color = MaterialTheme.colorScheme.primary
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AsyncImage(
                    model = video.thumbnailUrl,
                    contentDescription = video.displayTitle,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(width = 76.dp, height = 44.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = video.displayTitle,
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = buildString {
                            append(video.channelName)
                            if (state.isAudioOnlyMode) append(" • Audio")
                            if (state.isOfflinePlayback) append(" • Offline")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onTogglePlayPause,
                    modifier = Modifier.testTag("mini_player_play_pause")
                ) {
                    Icon(
                        imageVector = if (state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (state.isPlaying) "Pause" else "Play"
                    )
                }
                IconButton(
                    onClick = onNext,
                    modifier = Modifier.testTag("mini_player_next")
                ) {
                    Icon(Icons.Filled.SkipNext, contentDescription = "Next")
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("mini_player_close")
                ) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close player")
                }
            }
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
fun PlayerOverlay(
    playbackManager: PlaybackManager,
    state: PlayerUiState,
    commentsState: CommentsUiState,
    gestureControlsEnabled: Boolean,
    inPipMode: Boolean,
    isLiked: Boolean,
    isSubscribed: Boolean,
    onEnterPip: () -> Unit,
    onToggleLike: (VideoItem) -> Unit,
    onToggleSubscribe: (id: String, name: String, url: String, avatar: String, subs: Long) -> Unit,
    onWatchLater: (VideoItem) -> Unit,
    onAddToPlaylist: (VideoItem) -> Unit,
    onDownload: (VideoItem) -> Unit,
    onOpenChannel: (String, String) -> Unit,
    onLoadComments: (String) -> Unit,
    onLoadMoreComments: () -> Unit
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val view = LocalView.current
    val video = state.activeVideo ?: return
    val details = state.streamDetails

    var showControls by remember { mutableStateOf(true) }
    var lastInteractionMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var seekFeedback by remember { mutableStateOf<String?>(null) }
    var gestureIndicator by remember { mutableStateOf<Pair<String, Float>?>(null) }
    var playerBoxSize by remember { mutableStateOf(IntSize.Zero) }
    var isDescriptionExpanded by remember { mutableStateOf(false) }

    var showQualityDialog by remember { mutableStateOf(false) }
    var showAudioDialog by remember { mutableStateOf(false) }
    var showSubtitleDialog by remember { mutableStateOf(false) }
    var showSpeedDialog by remember { mutableStateOf(false) }
    var showChaptersSheet by remember { mutableStateOf(false) }
    var showQueueSheet by remember { mutableStateOf(false) }
    var showCommentsSheet by remember { mutableStateOf(false) }

    // Back button behavior
    BackHandler(enabled = state.isFullscreen || state.isPlayerExpanded) {
        if (state.isFullscreen) {
            playbackManager.setFullscreen(false)
        } else if (state.isPlayerExpanded) {
            playbackManager.setPlayerExpanded(false)
        }
    }

    // Handle fullscreen orientation and system bar visibility
    LaunchedEffect(state.isFullscreen, inPipMode) {
        val window = activity?.window ?: return@LaunchedEffect
        val controller = WindowCompat.getInsetsController(window, view)
        if (state.isFullscreen && !inPipMode) {
            activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            activity?.window?.let { win ->
                WindowCompat.getInsetsController(win, view).show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    // Auto-hide controls while playing
    LaunchedEffect(showControls, state.isPlaying, lastInteractionMs) {
        if (showControls && state.isPlaying) {
            delay(3500L)
            showControls = false
        }
    }

    // Auto-clear double-tap feedback
    LaunchedEffect(seekFeedback) {
        if (seekFeedback != null) {
            delay(850L)
            seekFeedback = null
        }
    }

    val audioManager = remember(context) {
        context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    }

    val videoSurface: @Composable (Modifier) -> Unit = { surfaceModifier ->
        Box(
            modifier = surfaceModifier
                .background(Color.Black)
                .onSizeChanged { playerBoxSize = it }
                .then(
                    if (inPipMode) Modifier else Modifier
                        .pointerInput(state.isScreenLocked, gestureControlsEnabled) {
                            detectTapGestures(
                                onTap = {
                                    showControls = !showControls
                                    lastInteractionMs = System.currentTimeMillis()
                                },
                                onDoubleTap = { offset ->
                                    if (state.isScreenLocked) return@detectTapGestures
                                    val w = playerBoxSize.width.coerceAtLeast(1)
                                    val fraction = offset.x / w.toFloat()
                                    when {
                                        fraction < 0.38f -> {
                                            playbackManager.seekBy(-10_000L)
                                            seekFeedback = "-10s"
                                        }
                                        fraction > 0.62f -> {
                                            playbackManager.seekBy(10_000L)
                                            seekFeedback = "+10s"
                                        }
                                        else -> playbackManager.togglePlayPause()
                                    }
                                    lastInteractionMs = System.currentTimeMillis()
                                }
                            )
                        }
                        .pointerInput(state.isScreenLocked, gestureControlsEnabled) {
                            if (!gestureControlsEnabled || state.isScreenLocked) return@pointerInput
                            var isLeftSide = true
                            var currentLevel = 0.5f
                            detectVerticalDragGestures(
                                onDragStart = { startOffset ->
                                    isLeftSide = startOffset.x < (playerBoxSize.width / 2f)
                                    currentLevel = if (isLeftSide) {
                                        val b = activity?.window?.attributes?.screenBrightness ?: -1f
                                        if (b < 0f) 0.5f else b
                                    } else {
                                        val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                                        audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxVol.toFloat()
                                    }
                                },
                                onVerticalDrag = { _, dragAmount ->
                                    val h = playerBoxSize.height.coerceAtLeast(200)
                                    val delta = -dragAmount / (h * 0.85f)
                                    currentLevel = (currentLevel + delta).coerceIn(0.01f, 1f)
                                    if (isLeftSide) {
                                        activity?.window?.let { win ->
                                            val lp = win.attributes
                                            lp.screenBrightness = currentLevel
                                            win.attributes = lp
                                        }
                                        gestureIndicator = "Brightness" to currentLevel
                                    } else {
                                        val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                                        val targetVol = (currentLevel * maxVol).roundToInt().coerceIn(0, maxVol)
                                        audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, targetVol, 0)
                                        gestureIndicator = "Volume" to currentLevel
                                    }
                                },
                                onDragEnd = { gestureIndicator = null },
                                onDragCancel = { gestureIndicator = null }
                            )
                        }
                )
        ) {
            if (state.isAudioOnlyMode && !inPipMode) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    AsyncImage(
                        model = video.thumbnailUrl,
                        contentDescription = video.displayTitle,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.6f)))
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Outlined.AudioFile,
                            contentDescription = "Audio only mode",
                            tint = Color.White,
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(Modifier.height(6.dp))
                        Text("Audio Only Mode", color = Color.White, style = MaterialTheme.typography.labelLarge)
                    }
                }
            } else {
                AndroidView(
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            useController = false
                            resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                            player = playbackManager.player
                        }
                    },
                    update = { pv ->
                        if (pv.player !== playbackManager.player) {
                            pv.player = playbackManager.player
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }

            if (!inPipMode) {
                // Buffering or Error overlay
                if (state.isLoading || (state.isBuffering && state.errorMessage == null)) {
                    CircularProgressIndicator(
                        color = Color.White,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }

                state.errorMessage?.let { err ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.8f))
                            .padding(20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = err,
                                color = Color.White,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Spacer(Modifier.height(12.dp))
                            Button(onClick = { playbackManager.retryCurrentVideo() }) {
                                Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Retry")
                            }
                        }
                    }
                }

                // Double-tap seek feedback
                seekFeedback?.let { label ->
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = Color.Black.copy(alpha = 0.72f),
                        modifier = Modifier.align(Alignment.Center)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (label.startsWith("-")) Icons.Outlined.Replay10 else Icons.Outlined.Forward10,
                                contentDescription = label,
                                tint = Color.White
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(label, color = Color.White, style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }

                // Brightness / Volume gesture pill
                gestureIndicator?.let { (label, level) ->
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color.Black.copy(alpha = 0.78f),
                        modifier = Modifier.align(Alignment.Center)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (label == "Brightness") Icons.Outlined.BrightnessHigh else Icons.Outlined.VolumeUp,
                                contentDescription = label,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "$label ${(level * 100).roundToInt()}%",
                                color = Color.White,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }

                // SponsorBlock skip badge
                state.activeSponsorSkippedMessage?.let { msg ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 12.dp)
                    ) {
                        Text(
                            text = msg,
                            color = MaterialTheme.colorScheme.onPrimary,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }

                // Controls HUD
                AnimatedVisibility(
                    visible = showControls && state.errorMessage == null,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier.fillMaxSize()
                ) {
                    if (state.isScreenLocked) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            Surface(
                                shape = RoundedCornerShape(24.dp),
                                color = Color.Black.copy(alpha = 0.7f),
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .padding(16.dp)
                                    .clickable {
                                        playbackManager.toggleScreenLock()
                                        lastInteractionMs = System.currentTimeMillis()
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Outlined.Lock, contentDescription = "Unlock screen", tint = Color.White)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Unlock", color = Color.White, style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.42f))
                        ) {
                            // Top HUD bar
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .align(Alignment.TopCenter)
                                    .padding(horizontal = 6.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = {
                                        if (state.isFullscreen) playbackManager.setFullscreen(false)
                                        else playbackManager.setPlayerExpanded(false)
                                    },
                                    modifier = Modifier.testTag("player_collapse_button")
                                ) {
                                    Icon(
                                        Icons.Outlined.KeyboardArrowDown,
                                        contentDescription = "Minimize player",
                                        tint = Color.White
                                    )
                                }
                                Spacer(Modifier.weight(1f))
                                if (!state.isOfflinePlayback && details != null) {
                                    IconButton(onClick = { playbackManager.setAudioOnlyMode(!state.isAudioOnlyMode) }) {
                                        Icon(
                                            Icons.Outlined.AudioFile,
                                            contentDescription = "Audio only",
                                            tint = if (state.isAudioOnlyMode) MaterialTheme.colorScheme.primary else Color.White
                                        )
                                    }
                                    if (details.subtitles.isNotEmpty()) {
                                        IconButton(onClick = { showSubtitleDialog = true }) {
                                            Icon(
                                                imageVector = if (state.selectedSubtitle != null) Icons.Outlined.Subtitles else Icons.Outlined.ClosedCaption,
                                                contentDescription = "Subtitles",
                                                tint = if (state.selectedSubtitle != null) MaterialTheme.colorScheme.primary else Color.White
                                            )
                                        }
                                    }
                                    IconButton(onClick = { showSpeedDialog = true }) {
                                        Icon(Icons.Outlined.Speed, contentDescription = "Speed", tint = Color.White)
                                    }
                                    IconButton(
                                        onClick = { showQualityDialog = true },
                                        modifier = Modifier.testTag("player_quality_button")
                                    ) {
                                        Icon(Icons.Outlined.Tune, contentDescription = "Quality", tint = Color.White)
                                    }
                                }
                                IconButton(onClick = { playbackManager.toggleScreenLock() }) {
                                    Icon(Icons.Outlined.LockOpen, contentDescription = "Lock controls", tint = Color.White)
                                }
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                    IconButton(onClick = onEnterPip) {
                                        Icon(Icons.Outlined.PictureInPictureAlt, contentDescription = "Picture in Picture", tint = Color.White)
                                    }
                                }
                            }

                            // Center transport controls
                            Row(
                                modifier = Modifier.align(Alignment.Center),
                                horizontalArrangement = Arrangement.spacedBy(24.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = {
                                        playbackManager.playPrevious()
                                        lastInteractionMs = System.currentTimeMillis()
                                    },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.Filled.SkipPrevious, contentDescription = "Previous", tint = Color.White, modifier = Modifier.size(34.dp))
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = Color.Black.copy(alpha = 0.55f),
                                    modifier = Modifier
                                        .size(62.dp)
                                        .clickable {
                                            playbackManager.togglePlayPause()
                                            lastInteractionMs = System.currentTimeMillis()
                                        }
                                        .testTag("player_play_pause_button")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                            contentDescription = if (state.isPlaying) "Pause" else "Play",
                                            tint = Color.White,
                                            modifier = Modifier.size(38.dp)
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        playbackManager.playNext()
                                        lastInteractionMs = System.currentTimeMillis()
                                    },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.Filled.SkipNext, contentDescription = "Next", tint = Color.White, modifier = Modifier.size(34.dp))
                                }
                            }

                            // Bottom seekbar & fullscreen row
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .align(Alignment.BottomCenter)
                                    .padding(horizontal = 12.dp, vertical = 4.dp)
                            ) {
                                var sliderDragging by remember { mutableStateOf(false) }
                                var dragPosMs by remember { mutableFloatStateOf(0f) }
                                val durationFloat = state.durationMs.coerceAtLeast(1L).toFloat()
                                val displayPos = if (sliderDragging) dragPosMs else state.currentPositionMs.toFloat().coerceIn(0f, durationFloat)

                                Box(modifier = Modifier.fillMaxWidth()) {
                                    // SponsorBlock segment markers under slider
                                    val segments = details?.sponsorSegments.orEmpty()
                                    if (segments.isNotEmpty() && state.durationMs > 0L) {
                                        Canvas(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(4.dp)
                                                .align(Alignment.Center)
                                                .padding(horizontal = 8.dp)
                                        ) {
                                            val totalSec = state.durationMs / 1000f
                                            segments.forEach { seg ->
                                                val startX = (seg.startSec / totalSec).coerceIn(0f, 1f) * size.width
                                                val endX = (seg.endSec / totalSec).coerceIn(0f, 1f) * size.width
                                                drawRect(
                                                    color = Color(0xFF00E676),
                                                    topLeft = Offset(startX, 0f),
                                                    size = Size((endX - startX).coerceAtLeast(4f), size.height)
                                                )
                                            }
                                        }
                                    }

                                    Slider(
                                        value = displayPos,
                                        onValueChange = {
                                            sliderDragging = true
                                            dragPosMs = it
                                            lastInteractionMs = System.currentTimeMillis()
                                        },
                                        onValueChangeFinished = {
                                            playbackManager.seekTo(dragPosMs.toLong())
                                            sliderDragging = false
                                        },
                                        valueRange = 0f..durationFloat,
                                        colors = SliderDefaults.colors(
                                            thumbColor = MaterialTheme.colorScheme.primary,
                                            activeTrackColor = MaterialTheme.colorScheme.primary,
                                            inactiveTrackColor = Color.White.copy(alpha = 0.35f)
                                        ),
                                        modifier = Modifier.fillMaxWidth().height(28.dp)
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${Formatters.formatDurationMs(displayPos.toLong())} / ${Formatters.formatDurationMs(state.durationMs)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White
                                    )
                                    if (state.selectedVideoOption != null && !state.isAudioOnlyMode) {
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = state.selectedVideoOption.resolution,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White.copy(alpha = 0.8f)
                                        )
                                    }
                                    if (state.playbackSpeed != 1.0f) {
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = "${state.playbackSpeed}x",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Spacer(Modifier.weight(1f))
                                    IconButton(
                                        onClick = { playbackManager.setFullscreen(!state.isFullscreen) },
                                        modifier = Modifier.testTag("player_fullscreen_button")
                                    ) {
                                        Icon(
                                            imageVector = if (state.isFullscreen) Icons.Outlined.FullscreenExit else Icons.Outlined.Fullscreen,
                                            contentDescription = if (state.isFullscreen) "Exit fullscreen" else "Fullscreen",
                                            tint = Color.White
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // PiP or Fullscreen renders ONLY video surface
    if (inPipMode || state.isFullscreen) {
        Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
            videoSurface(Modifier.fillMaxSize())
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .statusBarsPadding()
        ) {
            videoSurface(
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
            )

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                item {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                        Text(
                            text = video.displayTitle,
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.clickable { isDescriptionExpanded = !isDescriptionExpanded }
                        )
                        Spacer(Modifier.height(6.dp))
                        val metaLine = buildList {
                            val views = Formatters.formatViews(details?.viewCount ?: video.viewCount)
                            if (views.isNotEmpty()) add(views)
                            val date = details?.uploadDateText ?: video.uploadDateText
                            if (date.isNotBlank()) add(date)
                            if (state.isUsingSoftwareFallback) add("Software Decoder")
                        }.joinToString(" • ")
                        Text(
                            text = metaLine,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Action Chips Row
                item {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item {
                            AssistChip(
                                onClick = { onToggleLike(video) },
                                label = { Text(if (isLiked) "Liked" else "Like") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (isLiked) Icons.Filled.ThumbUp else Icons.Outlined.ThumbUp,
                                        contentDescription = "Like",
                                        tint = if (isLiked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                    )
                                },
                                modifier = Modifier.testTag("player_like_button")
                            )
                        }
                        item {
                            AssistChip(
                                onClick = { onWatchLater(video) },
                                label = { Text("Watch Later") },
                                leadingIcon = { Icon(Icons.Outlined.WatchLater, contentDescription = null) }
                            )
                        }
                        item {
                            AssistChip(
                                onClick = { onAddToPlaylist(video) },
                                label = { Text("Save") },
                                leadingIcon = { Icon(Icons.Outlined.PlaylistAdd, contentDescription = null) }
                            )
                        }
                        if (!video.isLive && !state.isOfflinePlayback) {
                            item {
                                AssistChip(
                                    onClick = { onDownload(video) },
                                    label = { Text("Download") },
                                    leadingIcon = { Icon(Icons.Outlined.Download, contentDescription = null) },
                                    modifier = Modifier.testTag("player_download_button")
                                )
                            }
                        }
                        item {
                            AssistChip(
                                onClick = { Formatters.shareVideo(context, video.displayTitle, video.url) },
                                label = { Text("Share") },
                                leadingIcon = { Icon(Icons.Outlined.Share, contentDescription = null) }
                            )
                        }
                        item {
                            AssistChip(
                                onClick = { showQueueSheet = true },
                                label = { Text("Queue (${state.queue.size})") },
                                leadingIcon = { Icon(Icons.AutoMirrored.Outlined.QueueMusic, contentDescription = null) }
                            )
                        }
                        if (details != null && details.audioStreams.size > 1) {
                            item {
                                AssistChip(
                                    onClick = { showAudioDialog = true },
                                    label = { Text("Audio Track") },
                                    leadingIcon = { Icon(Icons.Outlined.AudioFile, contentDescription = null) }
                                )
                            }
                        }
                    }
                }

                // Channel row
                item {
                    HorizontalDivider(modifier = Modifier.padding(top = 10.dp), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = (details?.channelUrl ?: video.channelUrl).isNotBlank()) {
                                playbackManager.setPlayerExpanded(false)
                                onOpenChannel(details?.channelUrl ?: video.channelUrl, details?.channelName ?: video.channelName)
                            }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AsyncImage(
                            model = details?.channelAvatarUrl ?: video.channelAvatarUrl,
                            contentDescription = video.channelName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = details?.channelName ?: video.channelName,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val subs = Formatters.formatSubscribers(details?.subscriberCount ?: -1L)
                            if (subs.isNotEmpty()) {
                                Text(
                                    text = subs,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Button(
                            onClick = {
                                onToggleSubscribe(
                                    details?.channelId ?: video.channelId,
                                    details?.channelName ?: video.channelName,
                                    details?.channelUrl ?: video.channelUrl,
                                    details?.channelAvatarUrl ?: video.channelAvatarUrl,
                                    details?.subscriberCount ?: -1L
                                )
                            },
                            colors = if (isSubscribed) {
                                ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    contentColor = MaterialTheme.colorScheme.onSurface
                                )
                            } else {
                                ButtonDefaults.buttonColors()
                            },
                            modifier = Modifier.testTag("player_subscribe_button")
                        ) {
                            Text(if (isSubscribed) "Subscribed" else "Subscribe")
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                }

                // Description expandable
                if (!details?.description.isNullOrBlank()) {
                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                .clickable { isDescriptionExpanded = !isDescriptionExpanded },
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = details!!.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = if (isDescriptionExpanded) Int.MAX_VALUE else 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (isDescriptionExpanded) "Show less" else "Show more",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }
                        }
                    }
                }

                // Chapters strip
                if (details != null && details.chapters.isNotEmpty()) {
                    item {
                        Column(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Chapters", style = MaterialTheme.typography.titleSmall)
                                TextButton(onClick = { showChaptersSheet = true }) { Text("View all") }
                            }
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 12.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(details.chapters) { chap ->
                                    Card(
                                        modifier = Modifier
                                            .width(156.dp)
                                            .clickable { playbackManager.seekTo(chap.startTimeSeconds * 1000L) },
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp)) {
                                            Text(
                                                text = Formatters.formatDuration(chap.startTimeSeconds.toLong()),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Spacer(Modifier.height(2.dp))
                                            Text(
                                                text = chap.title,
                                                style = MaterialTheme.typography.labelMedium,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Comments preview card
                if (!state.isOfflinePlayback) {
                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                .clickable {
                                    onLoadComments(video.url.ifBlank { video.videoId })
                                    showCommentsSheet = true
                                }
                                .testTag("player_comments_card"),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Outlined.Comment, contentDescription = null)
                                Spacer(Modifier.width(10.dp))
                                Text("Comments", style = MaterialTheme.typography.titleSmall)
                                Spacer(Modifier.weight(1f))
                                Text(
                                    text = "Tap to view",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Related videos
                if (details != null && details.relatedVideos.isNotEmpty()) {
                    item {
                        Text(
                            text = "Up next",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }
                    items(details.relatedVideos, key = { "rel_${it.videoId}" }) { related ->
                        VideoCard(
                            video = related,
                            compactHorizontal = true,
                            onClick = {
                                playbackManager.playVideo(related, details.relatedVideos, expandPlayer = true)
                            },
                            onChannelClick = if (related.channelUrl.isNotBlank()) {
                                {
                                    playbackManager.setPlayerExpanded(false)
                                    onOpenChannel(related.channelUrl, related.channelName)
                                }
                            } else null,
                            onWatchLaterClick = { onWatchLater(related) },
                            onAddToPlaylistClick = { onAddToPlaylist(related) },
                            onDownloadClick = { onDownload(related) }
                        )
                    }
                }
            }
        }
    }

    // Dialogs & Bottom Sheets
    if (showQualityDialog && details != null) {
        QualityPickerDialog(
            details = details,
            selectedVideo = state.selectedVideoOption,
            isAudioOnly = state.isAudioOnlyMode,
            onSelectQuality = { playbackManager.selectVideoQuality(it) },
            onSelectAudioOnly = { playbackManager.setAudioOnlyMode(true) },
            onDismiss = { showQualityDialog = false }
        )
    }

    if (showAudioDialog && details != null) {
        AudioTrackPickerDialog(
            tracks = details.audioStreams,
            selectedTrack = state.selectedAudioOption,
            onSelect = { playbackManager.selectAudioTrack(it) },
            onDismiss = { showAudioDialog = false }
        )
    }

    if (showSubtitleDialog && details != null) {
        SubtitlePickerDialog(
            subtitles = details.subtitles,
            selectedSubtitle = state.selectedSubtitle,
            onSelect = { playbackManager.selectSubtitle(it) },
            onDismiss = { showSubtitleDialog = false }
        )
    }

    if (showSpeedDialog) {
        SpeedPickerDialog(
            currentSpeed = state.playbackSpeed,
            onSelectSpeed = { playbackManager.setPlaybackSpeed(it) },
            onDismiss = { showSpeedDialog = false }
        )
    }

    if (showChaptersSheet && details != null) {
        ChaptersBottomSheet(
            chapters = details.chapters,
            currentPositionMs = state.currentPositionMs,
            onSelectChapter = { playbackManager.seekTo(it.startTimeSeconds * 1000L) },
            onDismiss = { showChaptersSheet = false }
        )
    }

    if (showQueueSheet) {
        QueueBottomSheet(
            queue = state.queue,
            currentIndex = state.queueIndex,
            isShuffleEnabled = state.isShuffleEnabled,
            repeatMode = state.repeatMode,
            onToggleShuffle = { playbackManager.toggleShuffle() },
            onCycleRepeat = { playbackManager.cycleRepeatMode() },
            onSelectVideo = { playbackManager.playVideo(it, state.queue, expandPlayer = true) },
            onDismiss = { showQueueSheet = false }
        )
    }

    if (showCommentsSheet) {
        CommentsBottomSheet(
            state = commentsState,
            onLoadMore = onLoadMoreComments,
            onRetry = { onLoadComments(video.url.ifBlank { video.videoId }) },
            onDismiss = { showCommentsSheet = false }
        )
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
