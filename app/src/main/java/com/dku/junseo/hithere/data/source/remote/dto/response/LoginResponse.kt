package com.dku.junseo.hithere.data.source.remote.dto.response

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class LoginResponse(
    val userId: String,
    val email: String,
    val nickname: String,
    val token: String,
    val refreshToken: String,
    val profileImage: String? = null,
    val studentId: String,
    val createdAt: String
)
