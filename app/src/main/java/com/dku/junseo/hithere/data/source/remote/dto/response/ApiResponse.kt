package com.dku.junseo.hithere.data.source.remote.dto.response

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class ApiResponse<T>(
    val success: Boolean,
    val data: T? = null,
    val error: ErrorResponse? = null,
    val timestamp: String
)

@JsonClass(generateAdapter = true)
data class ErrorResponse(
    val code: String,
    val message: String,
    val details: Map<String, Any>? = null
)
