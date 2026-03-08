package com.aperture.app.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.preferencesDataStore by preferencesDataStore(name = "user_preferences")

class PreferencesManager(private val context: Context) {

    companion object {
        private val CACHED_PROFILES_KEY = stringPreferencesKey("cached_profiles")
        private val LAST_BACKGROUND_KEY = longPreferencesKey("last_background_timestamp")
        private val SUBTITLE_LANGUAGE_KEY = stringPreferencesKey("subtitle_language")
        private val PLAYBACK_SPEED_KEY = stringPreferencesKey("playback_speed")

        @Volatile
        private var instance: PreferencesManager? = null

        fun getInstance(context: Context): PreferencesManager {
            return instance ?: synchronized(this) {
                instance ?: PreferencesManager(context.applicationContext).also { instance = it }
            }
        }
    }

    val cachedProfiles: Flow<String?> = context.preferencesDataStore.data.map { prefs ->
        prefs[CACHED_PROFILES_KEY]
    }

    val lastBackgroundTimestamp: Flow<Long> = context.preferencesDataStore.data.map { prefs ->
        prefs[LAST_BACKGROUND_KEY] ?: 0L
    }

    val subtitleLanguage: Flow<String?> = context.preferencesDataStore.data.map { prefs ->
        prefs[SUBTITLE_LANGUAGE_KEY]
    }

    val playbackSpeed: Flow<String> = context.preferencesDataStore.data.map { prefs ->
        prefs[PLAYBACK_SPEED_KEY] ?: "1.0"
    }

    suspend fun saveCachedProfiles(json: String) {
        context.preferencesDataStore.edit { prefs ->
            prefs[CACHED_PROFILES_KEY] = json
        }
    }

    suspend fun saveLastBackgroundTimestamp(timestamp: Long) {
        context.preferencesDataStore.edit { prefs ->
            prefs[LAST_BACKGROUND_KEY] = timestamp
        }
    }

    suspend fun saveSubtitleLanguage(language: String) {
        context.preferencesDataStore.edit { prefs ->
            prefs[SUBTITLE_LANGUAGE_KEY] = language
        }
    }

    suspend fun savePlaybackSpeed(speed: String) {
        context.preferencesDataStore.edit { prefs ->
            prefs[PLAYBACK_SPEED_KEY] = speed
        }
    }

    suspend fun clearAll() {
        context.preferencesDataStore.edit { it.clear() }
    }
}
