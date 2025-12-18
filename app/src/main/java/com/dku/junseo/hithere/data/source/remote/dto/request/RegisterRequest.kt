package com.dku.junseo.hithere.data.source.remote.dto.request

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class RegisterRequest(
    val firebaseUid: String,
    val email: String,
    val nickname: String,
    val studentId: String,
    val idToken: String
)
