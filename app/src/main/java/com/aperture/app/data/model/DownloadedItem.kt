package com.aperture.app.data.model

import kotlinx.serialization.Serializable

@Serializable
data class DownloadedItem(
    val contentId: String,
    val type: String,
    val title: String,
    val posterUrl: String?,
    val backdropUrl: String?,
    val seasonNumber: Int?,
    val episodeNumber: Int?,
    val episodeTitle: String?,
    val filePath: String,
    val fileSize: Long,
    val subtitles: List<LocalSubtitle>?
)

@Serializable
data class LocalSubtitle(
    val language: String,
    val filePath: String
)
