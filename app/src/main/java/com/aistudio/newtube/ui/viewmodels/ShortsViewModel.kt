package com.aistudio.newtube.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.aistudio.newtube.di.AppContainer
import com.aistudio.newtube.domain.model.VideoItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ShortsUiState(
    val shorts: List<VideoItem> = emptyList(),
    val isLoading: Boolean = true,
    val error: String? = null
)

class ShortsViewModel(private val container: AppContainer) : ViewModel() {

    private val _uiState = MutableStateFlow(ShortsUiState())
    val uiState: StateFlow<ShortsUiState> = _uiState.asStateFlow()

    init {
        loadShorts(forceRefresh = false)
    }

    fun loadShorts(forceRefresh: Boolean = true) {
        _uiState.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            val res = container.youTubeRepository.fetchShortsFeed(forceRefresh)
            _uiState.update {
                if (res.isSuccess) {
                    it.copy(shorts = res.getOrThrow(), isLoading = false, error = null)
                } else {
                    it.copy(
                        isLoading = false,
                        error = res.exceptionOrNull()?.message ?: "Failed to load Shorts"
                    )
                }
            }
        }
    }

    companion object {
        fun factory(container: AppContainer) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = ShortsViewModel(container) as T
        }
    }
}
