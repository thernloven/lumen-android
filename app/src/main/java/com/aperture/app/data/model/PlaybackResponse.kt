package com.aperture.app.data.model

data class PlaybackResponse(
    val stream_url: String,
    val type: String?,
    val subtitles: List<SubtitleTrack>?
)
