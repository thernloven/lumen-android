package com.aperture.app.data.api

import com.aperture.app.data.model.*
import retrofit2.http.*

interface ApiService {

    // Auth
    @POST("auth/check-email")
    suspend fun checkEmail(@Body body: Map<String, String>): CheckEmailResponse

    @POST("auth/send-otp")
    suspend fun sendOtp(@Body body: Map<String, String>): SendOtpResponse

    @POST("auth/verify-otp")
    suspend fun verifyOtp(@Body body: VerifyOtpRequest): AuthResponse

    @POST("auth/verify-password")
    suspend fun verifyPassword(@Body body: VerifyPasswordRequest): AuthResponse

    @GET("auth/me")
    suspend fun getMe(): MeResponse

    @POST("auth/logout")
    suspend fun logout()

    @POST("auth/refresh")
    suspend fun refreshToken(@Body body: RefreshRequest): AuthResponse

    // Profiles
    @GET("profiles")
    suspend fun getProfiles(): ProfilesResponse

    @POST("profiles")
    suspend fun createProfile(@Body body: Map<String, String>): ProfileResponse

    @PATCH("profiles/{id}")
    suspend fun updateProfile(@Path("id") id: String, @Body body: Map<String, String>): ProfileResponse

    @DELETE("profiles/{id}")
    suspend fun deleteProfile(@Path("id") id: String)

    // Content
    @GET("library")
    suspend fun getLibrary(
        @Query("type") type: String? = null,
        @Query("profile_id") profileId: String? = null
    ): LibraryResponse

    @GET("library/continue-watching")
    suspend fun getContinueWatching(
        @Query("profile_id") profileId: String? = null
    ): ContinueWatchingResponse

    @GET("content/{id}")
    suspend fun getContentDetail(
        @Path("id") id: String,
        @Query("profile_id") profileId: String? = null
    ): ContentDetail

    @GET("content/{id}/play")
    suspend fun getPlaybackUrl(@Path("id") id: String): PlaybackResponse

    @GET("content/{id}/play/{season}/{episode}")
    suspend fun getEpisodePlaybackUrl(
        @Path("id") id: String,
        @Path("season") season: Int,
        @Path("episode") episode: Int
    ): PlaybackResponse

    @GET("content/{id}/progress")
    suspend fun getProgress(
        @Path("id") id: String,
        @Query("season") season: Int? = null,
        @Query("episode") episode: Int? = null,
        @Query("profile_id") profileId: String? = null
    ): ProgressResponse

    @PUT("content/{id}/progress")
    suspend fun saveProgress(
        @Path("id") id: String,
        @Body body: Map<String, Any>
    )

    // Subtitles
    @GET("subtitles/search")
    suspend fun searchSubtitles(
        @Query("content_id") contentId: String,
        @Query("season") season: Int? = null,
        @Query("episode") episode: Int? = null
    ): SubtitleSearchResponse

    @POST("subtitles/add")
    suspend fun addSubtitle(@Body body: Map<String, Any>): SubtitleAddResponse

    // Profile/Storage
    @GET("profile/storage")
    suspend fun getStorage(): StorageResponse
}
