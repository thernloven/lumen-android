package com.aperture.app.ui.screens.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.aperture.app.data.api.AuthInterceptor
import com.aperture.app.data.api.ApiService
import com.aperture.app.data.api.TokenManager
import com.aperture.app.data.model.ContentItem
import com.aperture.app.data.model.ContinueWatchingItem
import com.aperture.app.data.repository.ContentRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

sealed class HeroItem {
    data class ContinueWatchingHero(val item: ContinueWatchingItem, val libraryItem: ContentItem?) : HeroItem()
    data class LibraryHero(val item: ContentItem) : HeroItem()
}

data class HomeUiState(
    val library: List<ContentItem> = emptyList(),
    val continueWatching: List<ContinueWatchingItem> = emptyList(),
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val error: String? = null
) {
    val heroItem: HeroItem?
        get() {
            val cw = continueWatching.firstOrNull()
            if (cw != null) {
                val matchingLibrary = library.firstOrNull { it.id == cw.id }
                return HeroItem.ContinueWatchingHero(cw, matchingLibrary)
            }
            val lib = library.firstOrNull { it.backdrop_url != null && it.status == "ready" }
            return lib?.let { HeroItem.LibraryHero(it) }
        }

    val recentlyAdded: List<ContentItem>
        get() = library.filter { it.status == "ready" }.take(20)

    val movies: List<ContentItem>
        get() = library.filter { it.type == "movie" && it.status == "ready" }

    val series: List<ContentItem>
        get() = library.filter { it.type == "series" && it.status == "ready" }

    val genreSections: Map<String, List<ContentItem>>
        get() {
            val readyItems = library.filter { it.status == "ready" }
            val genreMap = mutableMapOf<String, MutableList<ContentItem>>()
            readyItems.forEach { item ->
                item.genres?.forEach { genre ->
                    genreMap.getOrPut(genre) { mutableListOf() }.add(item)
                }
            }
            return genreMap.filter { it.value.size >= 3 }
        }
}

class HomeViewModel(application: Application) : AndroidViewModel(application) {

    private val tokenManager = TokenManager.getInstance(application)
    private val contentRepository: ContentRepository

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

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        loadData()
    }

    fun loadData() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)

            val libraryResult = contentRepository.getLibrary()
            libraryResult.onSuccess { items ->
                _uiState.value = _uiState.value.copy(library = items)
            }.onFailure { e ->
                _uiState.value = _uiState.value.copy(error = e.message)
            }

            val continueResult = contentRepository.getContinueWatching()
            continueResult.onSuccess { items ->
                _uiState.value = _uiState.value.copy(continueWatching = items)
            }

            _uiState.value = _uiState.value.copy(isLoading = false)
        }
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isRefreshing = true)

            val libraryResult = contentRepository.getLibrary()
            libraryResult.onSuccess { items ->
                _uiState.value = _uiState.value.copy(library = items)
            }

            val continueResult = contentRepository.getContinueWatching()
            continueResult.onSuccess { items ->
                _uiState.value = _uiState.value.copy(continueWatching = items)
            }

            _uiState.value = _uiState.value.copy(isRefreshing = false)
        }
    }
}
