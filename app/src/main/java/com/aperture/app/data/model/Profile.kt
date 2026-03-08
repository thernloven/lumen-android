package com.aperture.app.data.model

data class Profile(
    val id: String,
    val name: String,
    val avatar_url: String?,
    val is_owner: Boolean
)
