package com.aperture.app.data.model

data class ContentItem(
    val id: String,
    val type: String,
    val title: String,
    val year: Int?,
    val poster_url: String?,
    val backdrop_url: String?,
    val rating: Double?,
    val runtime: Int?,
    val status: String?,
    val genres: List<String>?
)
