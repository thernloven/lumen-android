package com.aperture.app.data.repository

import com.aperture.app.data.api.ApiService
import com.aperture.app.data.api.TokenManager
import com.aperture.app.data.model.*

class ContentRepository(
    private val apiService: ApiService,
    private val tokenManager: TokenManager
) {

    companion object {
        @Volatile
        private var instance: ContentRepository? = null

        fun getInstance(apiService: ApiService, tokenManager: TokenManager): ContentRepository {
            return instance ?: synchronized(this) {
                instance ?: ContentRepository(apiService, tokenManager).also { instance = it }
            }
        }
    }

    private val profileId: String?
        get() = tokenManager.getProfileId()

    suspend fun getLibrary(type: String? = null): Result<List<ContentItem>> {
        return try {
            val response = apiService.getLibrary(type, profileId)
            Result.success(response.library)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getContinueWatching(): Result<List<ContinueWatchingItem>> {
        return try {
            val response = apiService.getContinueWatching(profileId)
            Result.success(response.items)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getContentDetail(id: String): Result<ContentDetail> {
        return try {
            val detail = apiService.getContentDetail(id, profileId)
            Result.success(detail)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getPlaybackUrl(id: String): Result<PlaybackResponse> {
        return try {
            val response = apiService.getPlaybackUrl(id)
            Result.success(response)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getEpisodePlaybackUrl(
        id: String,
        season: Int,
        episode: Int
    ): Result<PlaybackResponse> {
        return try {
            val response = apiService.getEpisodePlaybackUrl(id, season, episode)
            Result.success(response)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getProgress(id: String, season: Int? = null, episode: Int? = null): Result<ProgressResponse> {
        return try {
            val response = apiService.getProgress(id, season, episode, profileId)
            Result.success(response)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun saveProgress(
        id: String,
        position: Int,
        duration: Int,
        seasonNumber: Int? = null,
        episodeNumber: Int? = null
    ): Result<Unit> {
        return try {
            val body = mutableMapOf<String, Any>(
                "position" to position,
                "duration" to duration
            )
            profileId?.let { body["profile_id"] = it }
            seasonNumber?.let { body["season_number"] = it }
            episodeNumber?.let { body["episode_number"] = it }
            apiService.saveProgress(id, body)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun searchSubtitles(
        contentId: String,
        season: Int? = null,
        episode: Int? = null
    ): Result<List<OpenSubResult>> {
        return try {
            val response = apiService.searchSubtitles(contentId, season, episode)
            Result.success(response.results)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun addSubtitle(
        contentId: String,
        fileId: Int,
        language: String,
        season: Int? = null,
        episode: Int? = null
    ): Result<SubtitleAddResponse> {
        return try {
            val body = mutableMapOf<String, Any>(
                "content_id" to contentId,
                "file_id" to fileId,
                "language" to language
            )
            season?.let { body["season"] = it }
            episode?.let { body["episode"] = it }
            val response = apiService.addSubtitle(body)
            Result.success(response)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
