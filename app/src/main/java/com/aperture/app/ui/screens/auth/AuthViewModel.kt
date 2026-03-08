package com.aperture.app.ui.screens.auth

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.aperture.app.data.api.AuthInterceptor
import com.aperture.app.data.api.ApiService
import com.aperture.app.data.api.TokenManager
import com.aperture.app.data.local.PreferencesManager
import com.aperture.app.data.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

enum class AuthStep {
    LANDING,
    EMAIL,
    PASSWORD,
    OTP
}

data class AuthUiState(
    val step: AuthStep = AuthStep.LANDING,
    val email: String = "",
    val password: String = "",
    val otpCode: String = "",
    val isLoading: Boolean = false,
    val error: String? = null,
    val hasPassword: Boolean = false,
    val otpSent: Boolean = false
)

class AuthViewModel(application: Application) : AndroidViewModel(application) {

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

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    fun updateEmail(email: String) {
        _uiState.value = _uiState.value.copy(email = email, error = null)
    }

    fun updatePassword(password: String) {
        _uiState.value = _uiState.value.copy(password = password, error = null)
    }

    fun updateOtpCode(code: String) {
        _uiState.value = _uiState.value.copy(otpCode = code, error = null)
    }

    fun goToEmail() {
        _uiState.value = _uiState.value.copy(step = AuthStep.EMAIL, error = null)
    }

    fun goBack() {
        val currentStep = _uiState.value.step
        val newStep = when (currentStep) {
            AuthStep.EMAIL -> AuthStep.LANDING
            AuthStep.PASSWORD, AuthStep.OTP -> AuthStep.EMAIL
            AuthStep.LANDING -> AuthStep.LANDING
        }
        _uiState.value = _uiState.value.copy(step = newStep, error = null)
    }

    fun checkEmail() {
        val email = _uiState.value.email.trim()
        if (email.isEmpty()) {
            _uiState.value = _uiState.value.copy(error = "Please enter your email")
            return
        }

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)

            val result = authRepository.checkEmail(email)
            result.onSuccess { response ->
                if (response.hasPassword) {
                    _uiState.value = _uiState.value.copy(
                        step = AuthStep.PASSWORD,
                        hasPassword = true,
                        isLoading = false
                    )
                } else {
                    // Send OTP
                    val otpResult = authRepository.sendOtp(email)
                    otpResult.onSuccess {
                        _uiState.value = _uiState.value.copy(
                            step = AuthStep.OTP,
                            hasPassword = false,
                            otpSent = true,
                            isLoading = false
                        )
                    }.onFailure { e ->
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            error = e.message ?: "Failed to send verification code"
                        )
                    }
                }
            }.onFailure { e ->
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = e.message ?: "Failed to check email"
                )
            }
        }
    }

    fun verifyPassword(onSuccess: () -> Unit) {
        val email = _uiState.value.email.trim()
        val password = _uiState.value.password

        if (password.isEmpty()) {
            _uiState.value = _uiState.value.copy(error = "Please enter your password")
            return
        }

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)

            val result = authRepository.verifyPassword(email, password)
            result.onSuccess {
                _uiState.value = _uiState.value.copy(isLoading = false)
                onSuccess()
            }.onFailure { e ->
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = e.message ?: "Invalid password"
                )
            }
        }
    }

    fun verifyOtp(onSuccess: () -> Unit) {
        val email = _uiState.value.email.trim()
        val code = _uiState.value.otpCode.trim()

        if (code.isEmpty()) {
            _uiState.value = _uiState.value.copy(error = "Please enter the verification code")
            return
        }

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)

            val result = authRepository.verifyOtp(email, code)
            result.onSuccess {
                _uiState.value = _uiState.value.copy(isLoading = false)
                onSuccess()
            }.onFailure { e ->
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = e.message ?: "Invalid verification code"
                )
            }
        }
    }

    fun useOtpInstead() {
        val email = _uiState.value.email.trim()
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            val result = authRepository.sendOtp(email)
            result.onSuccess {
                _uiState.value = _uiState.value.copy(
                    step = AuthStep.OTP,
                    password = "",
                    isLoading = false,
                    otpSent = true
                )
            }.onFailure { e ->
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = e.message ?: "Failed to send code"
                )
            }
        }
    }

    fun resendOtp() {
        val email = _uiState.value.email.trim()
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            val result = authRepository.sendOtp(email)
            result.onSuccess {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    otpSent = true,
                    error = null
                )
            }.onFailure { e ->
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = e.message ?: "Failed to resend code"
                )
            }
        }
    }
}
