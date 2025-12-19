package com.dku.junseo.hithere.data.source.remote.dto.response

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class AuthLoginResponse(
    val userId: String,
    val token: String,
    val refreshToken: String,
    val expiresIn: Long,
    val loggedInAt: String
)

@JsonClass(generateAdapter = true)
data class AuthRegisterResponse(
    val userId: String,
    val email: String,
    val token: String,
    val refreshToken: String,
    val registeredAt: String
)

@JsonClass(generateAdapter = true)
data class AuthRefreshTokenResponse(
    val token: String,
    val refreshToken: String,
    val expiresIn: Long,
    val refreshedAt: String
)
