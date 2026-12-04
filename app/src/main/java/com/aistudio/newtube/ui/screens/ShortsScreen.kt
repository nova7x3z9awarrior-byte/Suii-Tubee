package com.aistudio.newtube.ui.screens

import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.aistudio.newtube.domain.model.VideoItem
import com.aistudio.newtube.ui.utils.Formatters
import com.aistudio.newtube.ui.viewmodels.MainViewModel
import com.aistudio.newtube.ui.viewmodels.ShortsViewModel

@OptIn(UnstableApi::class)
@Composable
fun ShortsScreen(
    shortsViewModel: ShortsViewModel,
    mainViewModel: MainViewModel,
    onOpenChannel: (String, String) -> Unit,
    bottomPadding: Dp = 0.dp
) {
    val state by shortsViewModel.uiState.collectAsStateWithLifecycle()
    val playerState by mainViewModel.playerState.collectAsStateWithLifecycle()
    val subscriptions by mainViewModel.subscriptions.collectAsStateWithLifecycle()
    val likedVideos by mainViewModel.likedVideos.collectAsStateWithLifecycle()
    val commentsState by mainViewModel.commentsState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var showCommentsForUrl by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .padding(bottom = bottomPadding)
    ) {
        when {
            state.isLoading && state.shorts.isEmpty() -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            }
            state.error != null && state.shorts.isEmpty() -> {
                Column(
                    modifier = Modifier.align(Alignment.Center).padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(state.error ?: "Failed to load Shorts", color = Color.White)
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = { shortsViewModel.loadShorts(true) }) { Text("Retry") }
                }
            }
            state.shorts.isNotEmpty() -> {
                val pagerState = rememberPagerState(pageCount = { state.shorts.size })

                LaunchedEffect(pagerState.currentPage, state.shorts) {
                    val current = state.shorts.getOrNull(pagerState.currentPage) ?: return@LaunchedEffect
                    if (playerState.activeVideo?.videoId != current.videoId) {
                        mainViewModel.playbackManager.playVideo(
                            video = current,
                            queue = state.shorts,
                            expandPlayer = false
                        )
                    }
                }

                VerticalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize()
                ) { page ->
                    val shortItem = state.shorts[page]
                    val isCurrent = pagerState.currentPage == page
                    val isLiked = likedVideos.any { it.videoId == shortItem.videoId }
                    val isSubscribed = subscriptions.any {
                        it.channelId == shortItem.channelId || it.channelUrl == shortItem.channelUrl
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clickable {
                                if (isCurrent) mainViewModel.playbackManager.togglePlayPause()
                            }
                    ) {
                        if (isCurrent && !playerState.isLoading) {
                            AndroidView(
                                factory = { ctx ->
                                    PlayerView(ctx).apply {
                                        useController = false
                                        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                                        player = mainViewModel.playbackManager.player
                                    }
                                },
                                update = { view ->
                                    if (view.player !== mainViewModel.playbackManager.player) {
                                        view.player = mainViewModel.playbackManager.player
                                    }
                                },
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            AsyncImage(
                                model = shortItem.thumbnailUrl,
                                contentDescription = shortItem.displayTitle,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            if (isCurrent && playerState.isLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.align(Alignment.Center),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        if (isCurrent && !playerState.isPlaying && !playerState.isLoading && !playerState.isBuffering) {
                            Surface(
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.5f),
                                modifier = Modifier
                                    .size(64.dp)
                                    .align(Alignment.Center)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.PlayArrow,
                                        contentDescription = "Play",
                                        tint = Color.White,
                                        modifier = Modifier.size(38.dp)
                                    )
                                }
                            }
                        }

                        Text(
                            text = "Shorts",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .statusBarsPadding()
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        )

                        // Bottom info + right action rail
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .background(Color.Black.copy(alpha = 0.35f))
                                .padding(horizontal = 16.dp, vertical = 16.dp),
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "@${shortItem.channelName}",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White,
                                        modifier = Modifier.clickable(enabled = shortItem.channelUrl.isNotBlank()) {
                                            onOpenChannel(shortItem.channelUrl, shortItem.channelName)
                                        }
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = if (isSubscribed) Color.White.copy(alpha = 0.25f) else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.clickable {
                                            mainViewModel.toggleSubscribe(
                                                channelId = shortItem.channelId,
                                                channelName = shortItem.channelName,
                                                channelUrl = shortItem.channelUrl,
                                                avatarUrl = shortItem.channelAvatarUrl
                                            )
                                        }
                                    ) {
                                        Text(
                                            text = if (isSubscribed) "Subscribed" else "Subscribe",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = shortItem.displayTitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Spacer(Modifier.width(12.dp))

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                IconButton(
                                    onClick = { mainViewModel.toggleLike(shortItem) },
                                    modifier = Modifier.testTag("shorts_like_${shortItem.videoId}")
                                ) {
                                    Icon(
                                        imageVector = if (isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                        contentDescription = "Like",
                                        tint = if (isLiked) MaterialTheme.colorScheme.primary else Color.White
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        showCommentsForUrl = shortItem.url
                                        mainViewModel.loadComments(shortItem.url, refresh = true)
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.ChatBubbleOutline,
                                        contentDescription = "Comments",
                                        tint = Color.White
                                    )
                                }
                                IconButton(
                                    onClick = { Formatters.shareVideo(context, shortItem.displayTitle, shortItem.url) }
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Share,
                                        contentDescription = "Share",
                                        tint = Color.White
                                    )
                                }
                                IconButton(
                                    onClick = { mainViewModel.playbackManager.setPlayerExpanded(true) }
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Fullscreen,
                                        contentDescription = "Expand player",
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

    if (showCommentsForUrl != null) {
        ShortsCommentsSheet(
            commentsState = commentsState,
            onLoadMore = { mainViewModel.loadMoreComments() },
            onDismiss = { showCommentsForUrl = null }
        )
    }
}

@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ShortsCommentsSheet(
    commentsState: com.aistudio.newtube.ui.viewmodels.CommentsUiState,
    onLoadMore: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
            Text("Comments", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(10.dp))
            when {
                commentsState.isLoading && commentsState.items.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                commentsState.error != null && commentsState.items.isEmpty() -> {
                    Text(
                        commentsState.error,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 24.dp)
                    )
                }
                else -> {
                    LazyColumn(modifier = Modifier.height(360.dp)) {
                        items(commentsState.items, key = { it.id }) { comment ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                AsyncImage(
                                    model = comment.authorAvatarUrl,
                                    contentDescription = comment.authorName,
                                    modifier = Modifier.size(32.dp).clip(CircleShape)
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "${comment.authorName} • ${comment.publishedText}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(comment.text, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                        if (commentsState.nextPage != null) {
                            item {
                                Box(modifier = Modifier.fillMaxWidth().padding(12.dp), contentAlignment = Alignment.Center) {
                                    Button(onClick = onLoadMore) { Text("Load more") }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
