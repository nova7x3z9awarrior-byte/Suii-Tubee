package com.aistudio.newtube.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.aistudio.newtube.data.local.WatchHistoryEntity
import com.aistudio.newtube.di.AppContainer
import com.aistudio.newtube.domain.model.VideoItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class HomeCategory(val label: String, val query: String?) {
    FOR_YOU("Trending", null),
    MUSIC("Music", "new music videos"),
    GAMING("Gaming", "gaming highlights"),
    TECH("Tech", "technology reviews"),
    NEWS("News", "world news"),
    SPORTS("Sports", "sports highlights")
}

data class HomeUiState(
    val selectedCategory: HomeCategory = HomeCategory.FOR_YOU,
    val videos: List<VideoItem> = emptyList(),
    val isLoading: Boolean = true,
    val error: String? = null,
    val isGridLayout: Boolean = false
)

class HomeViewModel(private val container: AppContainer) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    val continueWatching: StateFlow<List<VideoItem>> = container.database.watchHistoryDao()
        .observeContinueWatching()
        .map { list -> list.map { it.toVideoItem() } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        loadCategory(HomeCategory.FOR_YOU)
    }

    fun selectCategory(category: HomeCategory) {
        if (_uiState.value.selectedCategory == category && _uiState.value.videos.isNotEmpty()) return
        loadCategory(category, forceRefresh = false)
    }

    fun refresh() {
        loadCategory(_uiState.value.selectedCategory, forceRefresh = true)
    }

    fun toggleLayoutMode() {
        _uiState.update { it.copy(isGridLayout = !it.isGridLayout) }
    }

    private fun loadCategory(category: HomeCategory, forceRefresh: Boolean = false) {
        _uiState.update { it.copy(selectedCategory = category, isLoading = true, error = null) }
        viewModelScope.launch {
            val result = if (category.query == null) {
                container.youTubeRepository.fetchKioskVideos("Trending", forceRefresh)
            } else {
                container.youTubeRepository.fetchCategoryFeed(category.query, forceRefresh)
            }
            _uiState.update { state ->
                if (result.isSuccess) {
                    state.copy(
                        videos = result.getOrThrow(),
                        isLoading = false,
                        error = null
                    )
                } else {
                    state.copy(
                        isLoading = false,
                        error = result.exceptionOrNull()?.message ?: "Unable to load feed. Check connection."
                    )
                }
            }
        }
    }

    companion object {
        fun factory(container: AppContainer) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = HomeViewModel(container) as T
        }
    }
}

fun WatchHistoryEntity.toVideoItem(): VideoItem = VideoItem(
    videoId = videoId,
    url = url,
    title = title,
    channelName = channelName,
    channelId = channelId,
    channelUrl = channelUrl,
    channelAvatarUrl = channelAvatarUrl,
    thumbnailUrl = thumbnailUrl,
    durationSeconds = durationSeconds,
    viewCount = viewCount,
    uploadDateText = uploadDateText,
    watchedPositionMs = watchedPositionMs,
    totalDurationMs = totalDurationMs,
    isLiked = isLiked,
    isShorts = isShorts
)
