package com.aperture.app.data.model

data class Episode(
    val season_number: Int,
    val episode_number: Int,
    val title: String?,
    val overview: String?,
    val runtime: Int?,
    val still_url: String?,
    val hls_key: String?,
    val status: String?,
    val vote_average: String?,
    val progress: EpisodeProgress?
)

data class EpisodeProgress(
    val position: Double,
    val duration: Double,
    val percent: Double
)
