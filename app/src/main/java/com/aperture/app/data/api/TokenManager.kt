package com.aperture.app.data.api

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking

private val Context.tokenDataStore by preferencesDataStore(name = "auth_tokens")

class TokenManager(private val context: Context) {

    companion object {
        private val ACCESS_TOKEN_KEY = stringPreferencesKey("access_token")
        private val REFRESH_TOKEN_KEY = stringPreferencesKey("refresh_token")
        private val PROFILE_ID_KEY = stringPreferencesKey("profile_id")

        @Volatile
        private var instance: TokenManager? = null

        fun getInstance(context: Context): TokenManager {
            return instance ?: synchronized(this) {
                instance ?: TokenManager(context.applicationContext).also { instance = it }
            }
        }
    }

    @Volatile
    private var cachedAccessToken: String? = null

    @Volatile
    private var cachedRefreshToken: String? = null

    @Volatile
    private var cachedProfileId: String? = null

    init {
        runBlocking {
            val prefs = context.tokenDataStore.data.first()
            cachedAccessToken = prefs[ACCESS_TOKEN_KEY]
            cachedRefreshToken = prefs[REFRESH_TOKEN_KEY]
            cachedProfileId = prefs[PROFILE_ID_KEY]
        }
    }

    val isLoggedIn: Flow<Boolean> = context.tokenDataStore.data.map { prefs ->
        prefs[ACCESS_TOKEN_KEY] != null
    }

    val profileIdFlow: Flow<String?> = context.tokenDataStore.data.map { prefs ->
        prefs[PROFILE_ID_KEY]
    }

    fun getAccessToken(): String? = cachedAccessToken

    fun getRefreshToken(): String? = cachedRefreshToken

    fun getProfileId(): String? = cachedProfileId

    suspend fun saveTokens(accessToken: String, refreshToken: String) {
        cachedAccessToken = accessToken
        cachedRefreshToken = refreshToken
        context.tokenDataStore.edit { prefs ->
            prefs[ACCESS_TOKEN_KEY] = accessToken
            prefs[REFRESH_TOKEN_KEY] = refreshToken
        }
    }

    suspend fun saveProfileId(profileId: String) {
        cachedProfileId = profileId
        context.tokenDataStore.edit { prefs ->
            prefs[PROFILE_ID_KEY] = profileId
        }
    }

    suspend fun clearAll() {
        cachedAccessToken = null
        cachedRefreshToken = null
        cachedProfileId = null
        context.tokenDataStore.edit { it.clear() }
    }

    suspend fun clearProfileId() {
        cachedProfileId = null
        context.tokenDataStore.edit { prefs ->
            prefs.remove(PROFILE_ID_KEY)
        }
    }
}
