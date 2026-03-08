package com.aperture.app.ui.screens.player

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.aperture.app.data.api.AuthInterceptor
import com.aperture.app.data.api.ApiService
import com.aperture.app.data.api.TokenManager
import com.aperture.app.data.model.ContentDetail
import com.aperture.app.data.model.Episode
import com.aperture.app.data.model.OpenSubResult
import com.aperture.app.data.model.PlaybackResponse
import com.aperture.app.data.model.SubtitleTrack
import com.aperture.app.data.repository.ContentRepository
import com.aperture.app.data.repository.DownloadRepository
import com.aperture.app.service.SubtitleManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

data class PlayerUiState(
    val streamUrl: String? = null,
    val isLoading: Boolean = true,
    val error: String? = null,
    val title: String = "",
    val subtitleTracks: List<SubtitleTrack> = emptyList(),
    val activeSubtitleLanguage: String? = null,
    val currentSubtitleText: String? = null,
    val showControls: Boolean = true,
    val isPlaying: Boolean = false,
    val currentPositionMs: Long = 0L,
    val durationMs: Long = 0L,
    val playbackSpeed: Float = 1.0f,
    val showSubtitlePicker: Boolean = false,
    val showSpeedPicker: Boolean = false,
    val initialSeekMs: Long = 0L,
    val nextEpisode: Episode? = null,
    val showNextEpisodeCountdown: Boolean = false,
    val nextEpisodeCountdown: Int = 10,
    val contentDetail: ContentDetail? = null,
    val showSubtitleSearch: Boolean = false,
    val subtitleSearchResults: List<OpenSubResult> = emptyList(),
    val isSearchingSubtitles: Boolean = false,
    val isAddingSubtitle: Boolean = false,
    val addingSubtitleId: String? = null
) {
    val progressPercent: Float
        get() = if (durationMs > 0) currentPositionMs.toFloat() / durationMs else 0f
}

class PlayerViewModel(application: Application) : AndroidViewModel(application) {

    private val tokenManager = TokenManager.getInstance(application)
    private val contentRepository: ContentRepository
    private val downloadRepository = DownloadRepository.getInstance(application)
    val subtitleManager = SubtitleManager()

    private var progressSaveJob: Job? = null
    private var controlHideJob: Job? = null
    private var countdownJob: Job? = null
    private var subtitleUpdateJob: Job? = null

    private var contentId: String = ""
    private var seasonNumber: Int? = null
    private var episodeNumber: Int? = null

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

    private val _uiState = MutableStateFlow(PlayerUiState())
    val uiState: StateFlow<PlayerUiState> = _uiState.asStateFlow()

    fun loadPlayback(contentId: String, season: Int?, episode: Int?) {
        this.contentId = contentId
        this.seasonNumber = season
        this.episodeNumber = episode

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)

            // Check for downloaded version first
            val downloaded = downloadRepository.getDownloadedItem(contentId, season, episode)
            if (downloaded != null) {
                val localSubs = downloaded.subtitles?.map {
                    SubtitleTrack(language = it.language, url = it.filePath)
                } ?: emptyList()

                _uiState.value = _uiState.value.copy(
                    streamUrl = downloaded.filePath,
                    title = buildTitle(downloaded.title, season, episode),
                    subtitleTracks = localSubs,
                    isLoading = false
                )

                // Load local subtitle files
                downloaded.subtitles?.forEach { sub ->
                    subtitleManager.loadFromFile(sub.language, sub.filePath)
                }
                return@launch
            }

            // Load from API
            val playbackResult = if (season != null && episode != null) {
                contentRepository.getEpisodePlaybackUrl(contentId, season, episode)
            } else {
                contentRepository.getPlaybackUrl(contentId)
            }

            playbackResult.onFailure { e ->
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = e.message ?: "Failed to load playback"
                )
                return@launch
            }

            val playback = playbackResult.getOrNull() ?: return@launch

            // Restore progress BEFORE setting stream URL so seek happens on load
            try {
                val progressResult = contentRepository.getProgress(contentId, season, episode)
                progressResult.onSuccess { progress ->
                    if (progress.position > 0) {
                        val seekMs = progress.position.toLong() * 1000
                        _uiState.value = _uiState.value.copy(initialSeekMs = seekMs)
                    }
                }
            } catch (_: Exception) {
                // Progress fetch may fail for new content
            }

            // Now set stream URL (triggers player setup with seek position ready)
            _uiState.value = _uiState.value.copy(
                streamUrl = playback.stream_url,
                subtitleTracks = playback.subtitles ?: emptyList(),
                isLoading = false
            )

            playback.subtitles?.let { subtitleManager.preloadTracks(it) }

            // Load content detail for title and next episode
            val detailResult = contentRepository.getContentDetail(contentId)
            detailResult.onSuccess { detail ->
                _uiState.value = _uiState.value.copy(
                    contentDetail = detail,
                    title = buildDetailTitle(detail, season, episode)
                )

                if (season != null && episode != null) {
                    val nextEp = findNextEpisode(detail, season, episode)
                    _uiState.value = _uiState.value.copy(nextEpisode = nextEp)
                }
            }
        }
    }

    private fun buildTitle(title: String, season: Int?, episode: Int?): String {
        return if (season != null && episode != null) {
            "$title - S${season}E${episode}"
        } else {
            title
        }
    }

    private fun buildDetailTitle(detail: ContentDetail, season: Int?, episode: Int?): String {
        if (season != null && episode != null) {
            val ep = detail.episodes?.find {
                it.season_number == season && it.episode_number == episode
            }
            val epTitle = ep?.title ?: "Episode $episode"
            return "${detail.title} - S${season}E${episode}: $epTitle"
        }
        return detail.title
    }

    private fun findNextEpisode(detail: ContentDetail, season: Int, episode: Int): Episode? {
        val episodes = detail.episodes ?: return null
        val sorted = episodes.filter { it.status == "ready" }
            .sortedWith(compareBy({ it.season_number }, { it.episode_number }))

        val currentIndex = sorted.indexOfFirst {
            it.season_number == season && it.episode_number == episode
        }
        return if (currentIndex >= 0 && currentIndex < sorted.size - 1) {
            sorted[currentIndex + 1]
        } else null
    }

    fun startProgressSaving() {
        progressSaveJob?.cancel()
        progressSaveJob = viewModelScope.launch {
            while (isActive) {
                delay(15_000)
                saveCurrentProgress()
            }
        }
    }

    fun stopProgressSaving() {
        progressSaveJob?.cancel()
        viewModelScope.launch { saveCurrentProgress() }
    }

    private suspend fun saveCurrentProgress() {
        val state = _uiState.value
        if (state.durationMs <= 0) return

        val positionSec = (state.currentPositionMs / 1000).toInt()
        val durationSec = (state.durationMs / 1000).toInt()

        contentRepository.saveProgress(
            id = contentId,
            position = positionSec,
            duration = durationSec,
            seasonNumber = seasonNumber,
            episodeNumber = episodeNumber
        )
    }

    fun updatePlaybackState(isPlaying: Boolean, positionMs: Long, durationMs: Long) {
        _uiState.value = _uiState.value.copy(
            isPlaying = isPlaying,
            currentPositionMs = positionMs,
            durationMs = durationMs
        )

        // Update subtitle text
        val subtitleText = subtitleManager.getActiveCue(positionMs)
        if (subtitleText != _uiState.value.currentSubtitleText) {
            _uiState.value = _uiState.value.copy(currentSubtitleText = subtitleText)
        }

        // Check for near-end (next episode countdown)
        if (durationMs > 0 && _uiState.value.nextEpisode != null) {
            val remainingMs = durationMs - positionMs
            if (remainingMs in 1..30_000 && !_uiState.value.showNextEpisodeCountdown) {
                showNextEpisodeCountdown()
            }
        }
    }

    fun toggleControls() {
        val show = !_uiState.value.showControls
        _uiState.value = _uiState.value.copy(showControls = show)
        if (show) {
            scheduleControlHide()
        }
    }

    fun showControls() {
        _uiState.value = _uiState.value.copy(showControls = true)
        scheduleControlHide()
    }

    private fun scheduleControlHide() {
        controlHideJob?.cancel()
        controlHideJob = viewModelScope.launch {
            delay(4_000)
            _uiState.value = _uiState.value.copy(showControls = false)
        }
    }

    fun selectSubtitle(language: String?) {
        subtitleManager.setActiveLanguage(language)
        _uiState.value = _uiState.value.copy(
            activeSubtitleLanguage = language,
            showSubtitlePicker = false,
            currentSubtitleText = null
        )
        scheduleControlHide()
    }

    fun toggleSubtitlePicker() {
        val opening = !_uiState.value.showSubtitlePicker
        _uiState.value = _uiState.value.copy(
            showSubtitlePicker = opening,
            showSpeedPicker = false
        )
        if (opening) {
            controlHideJob?.cancel()
        } else {
            scheduleControlHide()
        }
    }

    fun toggleSpeedPicker() {
        val opening = !_uiState.value.showSpeedPicker
        _uiState.value = _uiState.value.copy(
            showSpeedPicker = opening,
            showSubtitlePicker = false
        )
        if (opening) {
            controlHideJob?.cancel()
        } else {
            scheduleControlHide()
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        _uiState.value = _uiState.value.copy(
            playbackSpeed = speed,
            showSpeedPicker = false
        )
        scheduleControlHide()
    }

    fun showSubtitleSearch() {
        _uiState.value = _uiState.value.copy(
            showSubtitlePicker = false,
            showSubtitleSearch = true,
            isSearchingSubtitles = true
        )
        viewModelScope.launch {
            val result = contentRepository.searchSubtitles(contentId, seasonNumber, episodeNumber)
            result.onSuccess { results ->
                _uiState.value = _uiState.value.copy(
                    subtitleSearchResults = results,
                    isSearchingSubtitles = false
                )
            }.onFailure {
                _uiState.value = _uiState.value.copy(isSearchingSubtitles = false)
            }
        }
    }

    fun dismissSubtitleSearch() {
        _uiState.value = _uiState.value.copy(
            showSubtitleSearch = false,
            subtitleSearchResults = emptyList()
        )
    }

    fun addSubtitle(result: OpenSubResult) {
        _uiState.value = _uiState.value.copy(isAddingSubtitle = true, addingSubtitleId = result.id)
        viewModelScope.launch {
            val addResult = contentRepository.addSubtitle(
                contentId = contentId,
                fileId = result.file_id,
                language = result.language,
                season = seasonNumber,
                episode = episodeNumber
            )
            addResult.onSuccess { response ->
                val newTrack = SubtitleTrack(
                    language = response.language,
                    url = "https://api.negatv.io/api/subtitles/${response.vtt_key}"
                )
                val updatedTracks = _uiState.value.subtitleTracks + newTrack
                _uiState.value = _uiState.value.copy(
                    subtitleTracks = updatedTracks,
                    showSubtitleSearch = false,
                    subtitleSearchResults = emptyList(),
                    isAddingSubtitle = false,
                    addingSubtitleId = null,
                    activeSubtitleLanguage = response.language
                )
                // Load and activate the new subtitle
                subtitleManager.preloadTracks(listOf(newTrack))
                subtitleManager.setActiveLanguage(response.language)
            }.onFailure {
                _uiState.value = _uiState.value.copy(isAddingSubtitle = false, addingSubtitleId = null)
            }
        }
    }

    private fun showNextEpisodeCountdown() {
        _uiState.value = _uiState.value.copy(
            showNextEpisodeCountdown = true,
            nextEpisodeCountdown = 10
        )
        countdownJob?.cancel()
        countdownJob = viewModelScope.launch {
            for (i in 10 downTo 1) {
                _uiState.value = _uiState.value.copy(nextEpisodeCountdown = i)
                delay(1_000)
            }
            _uiState.value = _uiState.value.copy(showNextEpisodeCountdown = false)
        }
    }

    fun dismissNextEpisodeCountdown() {
        countdownJob?.cancel()
        _uiState.value = _uiState.value.copy(showNextEpisodeCountdown = false)
    }

    fun playNextEpisode() {
        val nextEp = _uiState.value.nextEpisode ?: return
        dismissNextEpisodeCountdown()

        viewModelScope.launch {
            saveCurrentProgress()
            subtitleManager.clear()
            _uiState.value = _uiState.value.copy(
                streamUrl = null,
                currentSubtitleText = null,
                activeSubtitleLanguage = null,
                subtitleTracks = emptyList(),
                initialSeekMs = 0L,
                nextEpisode = null,
                showNextEpisodeCountdown = false
            )
            loadPlayback(contentId, nextEp.season_number, nextEp.episode_number)
        }
    }

    override fun onCleared() {
        super.onCleared()
        progressSaveJob?.cancel()
        controlHideJob?.cancel()
        countdownJob?.cancel()
        subtitleUpdateJob?.cancel()
        subtitleManager.clear()
    }
}
