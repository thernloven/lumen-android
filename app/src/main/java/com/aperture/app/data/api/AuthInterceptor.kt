package com.aperture.app.data.api

import com.aperture.app.data.model.AuthResponse
import com.aperture.app.data.model.RefreshRequest
import com.google.gson.Gson
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response

class AuthInterceptor(
    private val tokenManager: TokenManager,
    private val baseUrl: String = "https://api.negatv.io/api/"
) : Interceptor {

    private val gson = Gson()

    @Volatile
    private var isRefreshing = false
    private val refreshLock = Object()

    private val authPaths = listOf(
        "auth/check-email",
        "auth/send-otp",
        "auth/verify-otp",
        "auth/verify-password",
        "auth/refresh"
    )

    override fun intercept(chain: Interceptor.Chain): Response {
        val originalRequest = chain.request()
        val path = originalRequest.url.encodedPath

        val isAuthEndpoint = authPaths.any { path.contains(it) }

        val request = if (!isAuthEndpoint) {
            val token = tokenManager.getAccessToken()
            if (token != null) {
                originalRequest.newBuilder()
                    .header("Authorization", "Bearer $token")
                    .build()
            } else {
                originalRequest
            }
        } else {
            originalRequest
        }

        val response = chain.proceed(request)

        if (response.code == 401 && !isAuthEndpoint) {
            response.close()
            val newToken = refreshTokenSync()
            return if (newToken != null) {
                val retryRequest = originalRequest.newBuilder()
                    .header("Authorization", "Bearer $newToken")
                    .build()
                chain.proceed(retryRequest)
            } else {
                response
            }
        }

        return response
    }

    private fun refreshTokenSync(): String? {
        synchronized(refreshLock) {
            if (isRefreshing) {
                // Another thread already refreshed; use the new cached token
                return tokenManager.getAccessToken()
            }

            isRefreshing = true
            try {
                val refreshToken = tokenManager.getRefreshToken() ?: return null

                val client = OkHttpClient.Builder().build()
                val jsonBody = gson.toJson(RefreshRequest(refreshToken))
                val requestBody = jsonBody.toRequestBody("application/json".toMediaType())

                val request = Request.Builder()
                    .url("${baseUrl}auth/refresh")
                    .post(requestBody)
                    .build()

                val response = client.newCall(request).execute()

                return if (response.isSuccessful) {
                    val body = response.body?.string()
                    val authResponse = gson.fromJson(body, AuthResponse::class.java)
                    runBlocking {
                        tokenManager.saveTokens(authResponse.accessToken, authResponse.refreshToken)
                    }
                    authResponse.accessToken
                } else {
                    runBlocking { tokenManager.clearAll() }
                    null
                }
            } finally {
                isRefreshing = false
            }
        }
    }
}
