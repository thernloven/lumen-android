package com.aperture.app.data.model

data class CheckEmailResponse(val exists: Boolean, val hasPassword: Boolean)
data class SendOtpResponse(val message: String)
data class VerifyOtpRequest(val email: String, val code: String)
data class VerifyPasswordRequest(val email: String, val password: String)
data class AuthResponse(val accessToken: String, val refreshToken: String, val sessionId: String?, val user: User)
data class RefreshRequest(val refreshToken: String)
data class MeResponse(val user: User)

// Wrapper responses
data class ProfilesResponse(val profiles: List<Profile>, val max_profiles: Int, val count: Int)
data class ProfileResponse(val profile: Profile)
data class LibraryResponse(val library: List<ContentItem>)
data class ContinueWatchingResponse(val items: List<ContinueWatchingItem>)
data class SubtitleSearchResponse(val results: List<OpenSubResult>)
data class SubtitleAddResponse(val message: String, val language: String, val vtt_key: String)

data class ContinueWatchingItem(
    val id: String,
    val type: String,
    val title: String,
    val backdrop_url: String?,
    val position: Int,
    val duration: Int,
    val season_number: Int?,
    val episode_number: Int?,
    val episode_title: String?,
    val percent: Int
)

data class ProgressResponse(val position: Int, val duration: Int, val percent: Int)
data class StorageResponse(val used_gb: Double, val limit_gb: Double)

data class OpenSubResult(
    val id: String,
    val file_id: Int,
    val language: String,
    val release: String,
    val download_count: Int,
    val fps: Double,
    val from_trusted: Boolean
)
