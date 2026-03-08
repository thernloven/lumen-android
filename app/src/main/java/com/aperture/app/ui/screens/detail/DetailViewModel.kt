package com.aperture.app.ui.screens.detail

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.aperture.app.data.api.AuthInterceptor
import com.aperture.app.data.api.ApiService
import com.aperture.app.data.api.TokenManager
import com.aperture.app.data.model.ContentDetail
import com.aperture.app.data.model.PlaybackResponse
import com.aperture.app.data.repository.ContentRepository
import com.aperture.app.data.repository.DownloadRepository
import com.aperture.app.service.DownloadService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

data class DetailUiState(
    val detail: ContentDetail? = null,
    val isLoading: Boolean = false,
    val error: String? = null,
    val selectedSeason: Int = 1,
    val isOverviewExpanded: Boolean = false,
    val movieProgress: MovieProgress? = null
)

data class MovieProgress(
    val position: Int,
    val duration: Int,
    val percent: Int
)

class DetailViewModel(application: Application) : AndroidViewModel(application) {

    private val tokenManager = TokenManager.getInstance(application)
    private val contentRepository: ContentRepository
    private val downloadRepository = DownloadRepository.getInstance(application)
    private val appContext = application.applicationContext

    init {
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        }
        val client = OkHttpClient.Builder()
            .addInterceptor(AuthInterceptor(tokenManager))
            .addInterceptor(logging)
            .build()
        val retrofit = Retrofit.Builder()
            .baseUrl("https://api.negatv.io/api/")
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
        val apiService = retrofit.create(ApiService::class.java)
        contentRepository = ContentRepository.getInstance(apiService, tokenManager)
    }

    private val _uiState = MutableStateFlow(DetailUiState())
    val uiState: StateFlow<DetailUiState> = _uiState.asStateFlow()

    val activeDownloads: StateFlow<Map<String, com.aperture.app.data.repository.ActiveDownloadInfo>> = downloadRepository.activeDownloads
    val completedDownloads: StateFlow<List<com.aperture.app.data.model.DownloadedItem>> = downloadRepository.downloads

    private var currentContentId: String = ""

    fun loadDetail(contentId: String) {
        currentContentId = contentId
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            val result = contentRepository.getContentDetail(contentId)
            result.onSuccess { detail ->
                _uiState.value = _uiState.value.copy(
                    detail = detail,
                    isLoading = false
                )
                // Fetch movie progress
                if (detail.type == "movie") {
                    loadMovieProgress(contentId)
                }
            }.onFailure { e ->
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = e.message ?: "Failed to load content"
                )
            }
        }
    }

    fun refreshDetail() {
        if (currentContentId.isNotEmpty()) {
            viewModelScope.launch {
                val result = contentRepository.getContentDetail(currentContentId)
                result.onSuccess { detail ->
                    _uiState.value = _uiState.value.copy(detail = detail)
                }
                if (_uiState.value.detail?.type == "movie") {
                    loadMovieProgress(currentContentId)
                }
            }
        }
    }

    private suspend fun loadMovieProgress(contentId: String) {
        try {
            val progressResult = contentRepository.getProgress(contentId)
            progressResult.onSuccess { progress ->
                _uiState.value = _uiState.value.copy(
                    movieProgress = MovieProgress(
                        position = progress.position,
                        duration = progress.duration,
                        percent = progress.percent
                    )
                )
            }
        } catch (_: Exception) {}
    }

    fun selectSeason(season: Int) {
        _uiState.value = _uiState.value.copy(selectedSeason = season)
    }

    fun toggleOverview() {
        _uiState.value = _uiState.value.copy(
            isOverviewExpanded = !_uiState.value.isOverviewExpanded
        )
    }

    fun downloadContent(contentId: String) {
        val detail = _uiState.value.detail ?: return
        android.util.Log.d("DownloadDebug", "downloadContent called for $contentId")

        viewModelScope.launch {
            android.util.Log.d("DownloadDebug", "Fetching playback URL...")
            val result = contentRepository.getPlaybackUrl(contentId)
            result.onSuccess { playback ->
                android.util.Log.d("DownloadDebug", "Got stream URL: ${playback.stream_url}")
                android.util.Log.d("DownloadDebug", "Starting DownloadService...")
                DownloadService.startDownload(
                    context = appContext,
                    streamUrl = playback.stream_url,
                    contentId = contentId,
                    type = detail.type,
                    title = detail.title,
                    posterUrl = detail.poster_url,
                    backdropUrl = detail.backdrop_url,
                    subtitles = playback.subtitles
                )
                android.util.Log.d("DownloadDebug", "DownloadService started")
            }.onFailure { e ->
                android.util.Log.e("DownloadDebug", "Failed to get playback URL", e)
            }
        }
    }

    fun downloadKey(contentId: String, season: Int? = null, episode: Int? = null): String {
        return if (season != null && episode != null) {
            "${contentId}_s${season}e${episode}"
        } else {
            contentId
        }
    }

    fun downloadEpisode(contentId: String, seasonNumber: Int, episodeNumber: Int) {
        val detail = _uiState.value.detail ?: return
        val episode = detail.episodes?.find {
            it.season_number == seasonNumber && it.episode_number == episodeNumber
        } ?: return

        viewModelScope.launch {
            val result = contentRepository.getEpisodePlaybackUrl(contentId, seasonNumber, episodeNumber)
            result.onSuccess { playback ->
                DownloadService.startDownload(
                    context = appContext,
                    streamUrl = playback.stream_url,
                    contentId = contentId,
                    type = "series",
                    title = detail.title,
                    posterUrl = detail.poster_url,
                    backdropUrl = detail.backdrop_url,
                    seasonNumber = seasonNumber,
                    episodeNumber = episodeNumber,
                    episodeTitle = episode.title,
                    subtitles = playback.subtitles
                )
            }
        }
    }

    fun cancelDownload(downloadKey: String) {
        DownloadService.cancelDownload(appContext, downloadKey)
    }

    fun isDownloaded(contentId: String, season: Int? = null, episode: Int? = null): Boolean {
        return downloadRepository.isDownloaded(contentId, season, episode)
    }
}
