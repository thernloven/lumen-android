package com.aperture.app.data.model

data class User(
    val id: String,
    val email: String,
    val name: String?,
    val avatar_url: String?,
    val plan: String?
)
