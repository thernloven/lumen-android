package com.aperture.app.ui.screens.profile

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.aperture.app.data.api.AuthInterceptor
import com.aperture.app.data.api.ApiService
import com.aperture.app.data.api.TokenManager
import com.aperture.app.data.local.PreferencesManager
import com.aperture.app.data.model.Profile
import com.aperture.app.data.model.StorageResponse
import com.aperture.app.data.model.User
import com.aperture.app.data.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

data class ProfileUiState(
    val profiles: List<Profile> = emptyList(),
    val user: User? = null,
    val storage: StorageResponse? = null,
    val isLoading: Boolean = false,
    val error: String? = null,
    val isEditMode: Boolean = false,
    val showCreateDialog: Boolean = false,
    val editingProfile: Profile? = null,
    val newProfileName: String = ""
)

class ProfileViewModel(application: Application) : AndroidViewModel(application) {

    private val tokenManager = TokenManager.getInstance(application)
    private val preferencesManager = PreferencesManager.getInstance(application)
    private val apiService: ApiService
    private val authRepository: AuthRepository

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
        apiService = retrofit.create(ApiService::class.java)
        authRepository = AuthRepository.getInstance(apiService, tokenManager, preferencesManager)
    }

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    fun getProfileId(): String? = authRepository.getProfileId()

    fun loadProfiles() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            val result = authRepository.getProfiles()
            result.onSuccess { response ->
                _uiState.value = _uiState.value.copy(
                    profiles = response.profiles,
                    isLoading = false
                )
            }.onFailure { e ->
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = e.message ?: "Failed to load profiles"
                )
            }
        }
    }

    fun loadUser() {
        viewModelScope.launch {
            val result = authRepository.getMe()
            result.onSuccess { user ->
                _uiState.value = _uiState.value.copy(user = user)
            }
        }
    }

    fun loadStorage() {
        viewModelScope.launch {
            val result = authRepository.getStorage()
            result.onSuccess { storage ->
                _uiState.value = _uiState.value.copy(storage = storage)
            }
        }
    }

    fun selectProfile(profile: Profile, onSelected: () -> Unit) {
        viewModelScope.launch {
            authRepository.selectProfile(profile.id)
            onSelected()
        }
    }

    fun toggleEditMode() {
        _uiState.value = _uiState.value.copy(isEditMode = !_uiState.value.isEditMode)
    }

    fun showCreateDialog() {
        _uiState.value = _uiState.value.copy(
            showCreateDialog = true,
            editingProfile = null,
            newProfileName = ""
        )
    }

    fun showEditDialog(profile: Profile) {
        _uiState.value = _uiState.value.copy(
            showCreateDialog = true,
            editingProfile = profile,
            newProfileName = profile.name
        )
    }

    fun dismissDialog() {
        _uiState.value = _uiState.value.copy(
            showCreateDialog = false,
            editingProfile = null,
            newProfileName = ""
        )
    }

    fun updateNewProfileName(name: String) {
        _uiState.value = _uiState.value.copy(newProfileName = name)
    }

    fun saveProfile() {
        val name = _uiState.value.newProfileName.trim()
        if (name.isEmpty()) return

        val editing = _uiState.value.editingProfile

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)

            if (editing != null) {
                val result = authRepository.updateProfile(editing.id, name)
                result.onSuccess {
                    dismissDialog()
                    loadProfiles()
                }.onFailure { e ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = e.message
                    )
                }
            } else {
                val result = authRepository.createProfile(name)
                result.onSuccess {
                    dismissDialog()
                    loadProfiles()
                }.onFailure { e ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = e.message
                    )
                }
            }
        }
    }

    fun deleteProfile(profile: Profile) {
        viewModelScope.launch {
            val result = authRepository.deleteProfile(profile.id)
            result.onSuccess {
                loadProfiles()
            }.onFailure { e ->
                _uiState.value = _uiState.value.copy(error = e.message)
            }
        }
    }

    fun logout(onLogout: () -> Unit) {
        viewModelScope.launch {
            authRepository.logout()
            onLogout()
        }
    }

    fun switchProfile(onSwitch: () -> Unit) {
        viewModelScope.launch {
            tokenManager.clearProfileId()
            onSwitch()
        }
    }
}
