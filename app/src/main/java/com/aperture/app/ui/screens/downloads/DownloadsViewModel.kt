package com.aperture.app.ui.screens.downloads

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.aperture.app.data.model.DownloadedItem
import com.aperture.app.data.repository.ActiveDownloadInfo
import com.aperture.app.data.repository.DownloadRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

data class DownloadsUiState(
    val downloads: List<DownloadedItem> = emptyList(),
    val activeDownloads: Map<String, ActiveDownloadInfo> = emptyMap()
)

class DownloadsViewModel(application: Application) : AndroidViewModel(application) {

    private val downloadRepository = DownloadRepository.getInstance(application)

    private val _uiState = MutableStateFlow(DownloadsUiState())
    val uiState: StateFlow<DownloadsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                downloadRepository.downloads,
                downloadRepository.activeDownloads
            ) { downloads, active ->
                DownloadsUiState(
                    downloads = downloads,
                    activeDownloads = active
                )
            }.collect { state ->
                _uiState.value = state
            }
        }
    }

    fun deleteDownload(item: DownloadedItem) {
        viewModelScope.launch {
            downloadRepository.removeDownload(
                contentId = item.contentId,
                seasonNumber = item.seasonNumber,
                episodeNumber = item.episodeNumber
            )
        }
    }

    fun deleteAllForContent(contentId: String) {
        viewModelScope.launch {
            val items = _uiState.value.downloads.filter { it.contentId == contentId }
            items.forEach { item ->
                downloadRepository.removeDownload(
                    contentId = item.contentId,
                    seasonNumber = item.seasonNumber,
                    episodeNumber = item.episodeNumber
                )
            }
        }
    }
}
