package com.aperture.app.data.repository

import com.aperture.app.data.api.ApiService
import com.aperture.app.data.api.TokenManager
import com.aperture.app.data.local.PreferencesManager
import com.aperture.app.data.model.*

class AuthRepository(
    private val apiService: ApiService,
    private val tokenManager: TokenManager,
    private val preferencesManager: PreferencesManager
) {

    companion object {
        @Volatile
        private var instance: AuthRepository? = null

        fun getInstance(
            apiService: ApiService,
            tokenManager: TokenManager,
            preferencesManager: PreferencesManager
        ): AuthRepository {
            return instance ?: synchronized(this) {
                instance ?: AuthRepository(apiService, tokenManager, preferencesManager).also {
                    instance = it
                }
            }
        }
    }

    fun isLoggedIn() = tokenManager.isLoggedIn
    fun profileIdFlow() = tokenManager.profileIdFlow
    fun getProfileId() = tokenManager.getProfileId()

    suspend fun checkEmail(email: String): Result<CheckEmailResponse> {
        return try {
            val response = apiService.checkEmail(mapOf("email" to email))
            Result.success(response)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun sendOtp(email: String): Result<SendOtpResponse> {
        return try {
            val response = apiService.sendOtp(mapOf("email" to email))
            Result.success(response)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun verifyOtp(email: String, code: String): Result<AuthResponse> {
        return try {
            val response = apiService.verifyOtp(VerifyOtpRequest(email, code))
            tokenManager.saveTokens(response.accessToken, response.refreshToken)
            Result.success(response)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun verifyPassword(email: String, password: String): Result<AuthResponse> {
        return try {
            val response = apiService.verifyPassword(VerifyPasswordRequest(email, password))
            tokenManager.saveTokens(response.accessToken, response.refreshToken)
            Result.success(response)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getMe(): Result<User> {
        return try {
            val response = apiService.getMe()
            Result.success(response.user)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getProfiles(): Result<ProfilesResponse> {
        return try {
            val response = apiService.getProfiles()
            Result.success(response)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun createProfile(name: String): Result<Profile> {
        return try {
            val response = apiService.createProfile(mapOf("name" to name))
            Result.success(response.profile)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateProfile(id: String, name: String): Result<Profile> {
        return try {
            val response = apiService.updateProfile(id, mapOf("name" to name))
            Result.success(response.profile)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteProfile(id: String): Result<Unit> {
        return try {
            apiService.deleteProfile(id)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun selectProfile(profileId: String) {
        tokenManager.saveProfileId(profileId)
    }

    suspend fun getStorage(): Result<StorageResponse> {
        return try {
            val storage = apiService.getStorage()
            Result.success(storage)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun logout() {
        try {
            apiService.logout()
        } catch (_: Exception) {
            // Ignore logout API errors
        }
        tokenManager.clearAll()
        preferencesManager.clearAll()
    }
}
