package com.aperture.app.ui.screens.library

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.aperture.app.data.api.AuthInterceptor
import com.aperture.app.data.api.ApiService
import com.aperture.app.data.api.TokenManager
import com.aperture.app.data.model.ContentItem
import com.aperture.app.data.repository.ContentRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

enum class LibraryFilter { ALL, MOVIES, SERIES }
enum class LibrarySort { TITLE, YEAR, RATING }

data class LibraryUiState(
    val allItems: List<ContentItem> = emptyList(),
    val filter: LibraryFilter = LibraryFilter.ALL,
    val sort: LibrarySort = LibrarySort.TITLE,
    val selectedGenre: String? = null,
    val searchQuery: String = "",
    val isLoading: Boolean = false,
    val isSearching: Boolean = false,
    val error: String? = null
) {
    val genres: List<String>
        get() = allItems.flatMap { it.genres ?: emptyList() }.distinct().sorted()

    val filteredItems: List<ContentItem>
        get() {
            var items = allItems.filter { it.status == "ready" }

            // Type filter
            items = when (filter) {
                LibraryFilter.ALL -> items
                LibraryFilter.MOVIES -> items.filter { it.type == "movie" }
                LibraryFilter.SERIES -> items.filter { it.type == "series" }
            }

            // Genre filter
            selectedGenre?.let { genre ->
                items = items.filter { it.genres?.contains(genre) == true }
            }

            // Search filter
            if (searchQuery.isNotBlank()) {
                val query = searchQuery.lowercase()
                items = items.filter {
                    it.title.lowercase().contains(query)
                }
            }

            // Sort
            items = when (sort) {
                LibrarySort.TITLE -> items.sortedBy { it.title.lowercase() }
                LibrarySort.YEAR -> items.sortedByDescending { it.year ?: 0 }
                LibrarySort.RATING -> items.sortedByDescending { it.rating ?: 0.0 }
            }

            return items
        }
}

class LibraryViewModel(application: Application) : AndroidViewModel(application) {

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

    private val _uiState = MutableStateFlow(LibraryUiState())
    val uiState: StateFlow<LibraryUiState> = _uiState.asStateFlow()

    init {
        loadLibrary()
    }

    fun loadLibrary() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            val result = contentRepository.getLibrary()
            result.onSuccess { items ->
                _uiState.value = _uiState.value.copy(
                    allItems = items,
                    isLoading = false
                )
            }.onFailure { e ->
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = e.message ?: "Failed to load library"
                )
            }
        }
    }

    fun setFilter(filter: LibraryFilter) {
        _uiState.value = _uiState.value.copy(filter = filter)
    }

    fun setSort(sort: LibrarySort) {
        _uiState.value = _uiState.value.copy(sort = sort)
    }

    fun setGenre(genre: String?) {
        _uiState.value = _uiState.value.copy(
            selectedGenre = if (_uiState.value.selectedGenre == genre) null else genre
        )
    }

    fun setSearchQuery(query: String) {
        _uiState.value = _uiState.value.copy(searchQuery = query)
    }

    fun toggleSearch() {
        val isSearching = !_uiState.value.isSearching
        _uiState.value = _uiState.value.copy(
            isSearching = isSearching,
            searchQuery = if (!isSearching) "" else _uiState.value.searchQuery
        )
    }
}
