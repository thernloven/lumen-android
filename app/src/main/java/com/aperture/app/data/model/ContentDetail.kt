package com.aperture.app.data.model

data class ContentDetail(
    val id: String,
    val type: String,
    val title: String,
    val tagline: String?,
    val overview: String?,
    val year: Int?,
    val poster_url: String?,
    val backdrop_url: String?,
    val rating: Double?,
    val runtime: Int?,
    val status: String?,
    val genres: List<String>?,
    val certification: String?,
    val cast: List<CastMember>?,
    val production_companies: List<ProductionCompany>?,
    val videos: List<Video>?,
    val number_of_seasons: Int?,
    val episodes: List<Episode>?,
    val imdb_id: String?,
    val budget: Long?,
    val revenue: Long?,
    val keywords: List<String>?,
    val similar: List<ContentItem>?
)

data class CastMember(
    val tmdb_person_id: Int?,
    val name: String,
    val character: String?,
    val profile_url: String?,
    val role: String?,
    val display_order: Int?
)

data class ProductionCompany(
    val name: String,
    val logo_url: String?
)

data class Video(
    val video_key: String,
    val name: String?,
    val type: String?
)
