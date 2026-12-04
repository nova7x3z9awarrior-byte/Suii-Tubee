package com.aistudio.newtube.ui.navigation

import kotlinx.serialization.Serializable

@Serializable
object HomeRoute

@Serializable
object ShortsRoute

@Serializable
object SubscriptionsRoute

@Serializable
object LibraryRoute

@Serializable
object SearchRoute

@Serializable
data class ChannelRoute(
    val channelUrl: String,
    val channelName: String = ""
)

@Serializable
data class PlaylistRoute(
    val localPlaylistId: Long = -1L,
    val remotePlaylistUrl: String = "",
    val title: String = "Playlist"
)

@Serializable
object DownloadsRoute

@Serializable
object SettingsRoute
